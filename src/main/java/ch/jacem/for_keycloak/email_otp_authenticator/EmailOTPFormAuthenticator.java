package ch.jacem.for_keycloak.email_otp_authenticator;

import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.RequiredActionFactory;
import org.keycloak.authentication.authenticators.browser.AbstractUsernameFormAuthenticator;
import org.keycloak.common.util.Base64Url;
import org.keycloak.crypto.KeyUse;
import org.keycloak.crypto.KeyWrapper;
import org.keycloak.email.EmailTemplateProvider;
import org.keycloak.events.Errors;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.jose.jws.Algorithm;
import org.keycloak.jose.jws.crypto.HashUtils;
import org.keycloak.models.AuthenticatorConfigModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.RoleModel;
import org.keycloak.models.SingleUseObjectProvider;
import org.keycloak.models.UserModel;
import org.keycloak.models.credential.OTPCredentialModel;
import org.keycloak.services.managers.AuthenticationManager;
import org.keycloak.services.messages.Messages;
import org.keycloak.sessions.AuthenticationSessionModel;

import ch.jacem.for_keycloak.email_otp_authenticator.authentication.authenticators.conditional.AcceptsFullContextInConfiguredFor;
import ch.jacem.for_keycloak.email_otp_authenticator.helpers.ConfigHelper;
import ch.jacem.for_keycloak.email_otp_authenticator.helpers.IssuanceLimiter;
import ch.jacem.for_keycloak.email_otp_authenticator.helpers.PluralRules;
import ch.jacem.for_keycloak.email_otp_authenticator.helpers.TrustDurationInfo;
import ch.jacem.for_keycloak.email_otp_authenticator.trust.TrustStore;

import org.jboss.logging.Logger;

public class EmailOTPFormAuthenticator extends AbstractUsernameFormAuthenticator implements AcceptsFullContextInConfiguredFor
{
    public static final String AUTH_NOTE_OTP_KEY = "for-kc-email-otp-key";
    public static final String AUTH_NOTE_OTP_CREATED_AT = "for-kc-email-otp-created-at";
    public static final String AUTH_NOTE_OTP_EMAIL = "for-kc-email-otp-email";

    public static final String OTP_FORM_TEMPLATE_NAME = "login-email-otp.ftl";
    public static final String OTP_FORM_CODE_INPUT_NAME = "email-otp";
    public static final String OTP_FORM_RESEND_ACTION_NAME = "resend-email";
    public static final String OTP_FORM_TRUST_DEVICE_NAME = "trust-device";

    public static final String OTP_EMAIL_TEMPLATE_NAME = "otp-email.ftl";
    public static final String OTP_EMAIL_SUBJECT_KEY = "emailOtpSubject";

    // Form messages for refused code requests; the cooldown key is suffixed with a plural category
    public static final String RESEND_COOLDOWN_MESSAGE_KEY_PREFIX = "errorResendCooldownEmailOtp";
    public static final String ISSUANCE_LIMIT_MESSAGE_KEY = "errorTooManyRequestsEmailOtp";

    // Event errors recorded when a code request is refused
    public static final String EVENT_ERROR_RESEND_COOLDOWN = "email_otp_resend_cooldown";
    public static final String EVENT_ERROR_ISSUANCE_LIMIT = "email_otp_issuance_limit";

    // Cookie name for device trust
    public static final String DEVICE_TRUST_COOKIE_NAME = "EMAIL_OTP_DEVICE_TRUST";

    // ACR values
    public static final String ACR_EMAIL_OTP = "email-otp";
    public static final String ACR_EMAIL_OTP_TRUSTED_DEVICE = "email-otp-trusted-device";
    public static final String ACR_EMAIL_OTP_TRUSTED_IP = "email-otp-trusted-ip";

    private static final Logger logger = Logger.getLogger(EmailOTPFormAuthenticator.class);

    @Override
    public void action(AuthenticationFlowContext context) {
        MultivaluedMap<String, String> inputData = context.getHttpRequest().getDecodedFormParameters();
        AuthenticationSessionModel authenticationSession = context.getAuthenticationSession();

        UserModel user = context.getUser();
        boolean userEnabled = this.enabledUser(context, user);
        // the brute force lock might be lifted/user enabled in the meantime -> we need to clear the auth session note
        if (userEnabled) {
            context.getAuthenticationSession().removeAuthNote(AbstractUsernameFormAuthenticator.SESSION_INVALID);
        }
        if("true".equals(context.getAuthenticationSession().getAuthNote(AbstractUsernameFormAuthenticator.SESSION_INVALID))) {
            context.getEvent().user(context.getUser()).error(Errors.INVALID_AUTHENTICATION_SESSION);
            // challenge already set by calling enabledUser() above
            return;
        }
        if (!userEnabled) {
            // error in context is set in enabledUser/isDisabledByBruteForce
            context.getAuthenticationSession().setAuthNote(AbstractUsernameFormAuthenticator.SESSION_INVALID, "true");
            return;
        }

        if (inputData.containsKey(OTP_FORM_RESEND_ACTION_NAME)) {
            // Refused requests use challenge() rather than failureChallenge() so they never
            // count as brute-force failures, and they leave the current code valid
            int cooldown = effectiveResendCooldown(
                ConfigHelper.getResendCooldownSeconds(context),
                ConfigHelper.getOtpLifetime(context)
            );
            String otpCreatedAt = authenticationSession.getAuthNote(AUTH_NOTE_OTP_CREATED_AT);
            long cooldownRemaining = resendCooldownRemaining(
                cooldown,
                otpCreatedAt,
                System.currentTimeMillis() / 1000
            );
            if (cooldownRemaining == 0 && !this.claimResend(context, cooldown, otpCreatedAt)) {
                // A concurrent resend of the same code (e.g. a double click) is already sending a new one
                cooldownRemaining = cooldown;
            }
            if (cooldownRemaining > 0) {
                logger.debugf("Resend refused for user %s, cooldown active for %d more seconds", user.getId(), cooldownRemaining);

                context.getEvent().user(user).error(EVENT_ERROR_RESEND_COOLDOWN);
                String lang = context.getSession().getContext().resolveLocale(user).getLanguage();
                context.challenge(
                    this.buildOtpForm(context, resendCooldownMessageKey(cooldownRemaining, lang), null, cooldownRemaining)
                );

                return;
            }

            logger.debug("Resending a new OTP");

            // Regenerate and resend a new OTP
            boolean issued = this.generateOtp(context, true);
            if (!issued) {
                // The current code stays, so let the next resend of it try the limit again
                this.releaseResend(context, cooldown, otpCreatedAt);
            }

            // Reshow the form
            context.challenge(
                this.buildOtpForm(context, issued ? null : ISSUANCE_LIMIT_MESSAGE_KEY, null)
            );

            return;
        }

        String otp = inputData.getFirst(OTP_FORM_CODE_INPUT_NAME);

        if (null == otp) {
            context.challenge(
                this.buildOtpForm(context, null, null)
            );

            return;
        }

        String expectedOtp = authenticationSession.getAuthNote(AUTH_NOTE_OTP_KEY);
        if (expectedOtp == null && IssuanceLimiter.isEnabled(ConfigHelper.getIssuanceLimit(context), ConfigHelper.getIssuanceLimitWindowSeconds(context))) {
            // The issuance limit refused this session's code, so there is nothing to guess and this is
            // not a failed attempt; try to send a code instead
            boolean issued = this.generateOtp(context, false);
            context.challenge(
                this.buildOtpForm(context, issued ? null : ISSUANCE_LIMIT_MESSAGE_KEY, null)
            );

            return;
        }

        if (otp.isEmpty() || expectedOtp == null || !MessageDigest.isEqual(
                otp.getBytes(StandardCharsets.UTF_8),
                expectedOtp.getBytes(StandardCharsets.UTF_8))) {
            context.getEvent().user(user).error(Errors.INVALID_USER_CREDENTIALS);
            context.failureChallenge(
                AuthenticationFlowError.INVALID_CREDENTIALS,
                this.buildOtpForm(context, "errorInvalidEmailOtp", OTP_FORM_CODE_INPUT_NAME)
            );

            return;
        }

        // Check if the OTP is expired, or was sent to an address the user no longer has
        if (this.isOtpExpired(context) || this.isOtpForAnotherEmail(context)) {
            // In this case, we generate a new OTP
            boolean issued = this.generateOtp(context, true);
            if (!issued) {
                // The issuance limit refused the replacement code (already recorded as an event). Like
                // any refused request this must not count as a brute-force failure; only the owner
                // holds the expired code.
                context.challenge(
                    this.buildOtpForm(context, ISSUANCE_LIMIT_MESSAGE_KEY, OTP_FORM_CODE_INPUT_NAME)
                );

                return;
            }

            context.getEvent().user(user).error(Errors.EXPIRED_CODE);
            context.failureChallenge(
                AuthenticationFlowError.INVALID_CREDENTIALS,
                this.buildOtpForm(context, "errorExpiredEmailOtp", OTP_FORM_CODE_INPUT_NAME)
            );

            return;
        }

        // OTP is correct
        authenticationSession.removeAuthNote(AUTH_NOTE_OTP_KEY);
        if (!authenticationSession.getAuthenticatedUser().isEmailVerified()) {
            authenticationSession.getAuthenticatedUser().setEmailVerified(true);
        }

        // Store trust entries
        storeTrustEntries(context, inputData);

        // Set ACR for actual OTP entry
        setAcr(context, ACR_EMAIL_OTP);

        // Report the otp credential type so a correct code clears the brute-force second-factor failures
        context.success(OTPCredentialModel.TYPE);
    }

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        // Check role condition - if user doesn't match criteria, skip this authenticator
        if (!this.shouldRequireOtp(context)) {
            // In REQUIRED mode: use success() to skip (allows role-based filtering)
            // In ALTERNATIVE mode: use attempted() to prevent 2FA bypass
            if (context.getExecution().isRequired()) {
                context.success();
            } else {
                context.attempted();
            }
            return;
        }

        UserModel user = context.getUser();
        RealmModel realm = context.getRealm();

        // Check if trust should be applied based on flow configuration
        boolean shouldApplyTrust = shouldApplyTrust(context);

        // Check device trust first (highest priority)
        if (shouldApplyTrust && ConfigHelper.isDeviceTrustEnabled(context)) {
            String cookieName = deviceTrustCookieName(realm, user);
            String signedToken = getCookieValue(context, cookieName);
            if (signedToken != null) {
                // Verify the signature and extract the original token
                String deviceToken = verifyDeviceToken(context.getSession(), realm, signedToken);
                if (deviceToken != null) {
                    TrustStore trustStore = getTrustStore(context);
                    if (trustStore != null && trustStore.isDeviceTrusted(realm, user, deviceToken)) {
                        logger.debugf("Device is trusted for user %s, skipping OTP", user.getId());
                        setAcr(context, ACR_EMAIL_OTP_TRUSTED_DEVICE);
                        context.success();
                        return;
                    }
                } else {
                    logger.debug("Device token signature verification failed");
                }
            } else if (migrateLegacyDeviceTrustCookie(context, cookieName)) {
                logger.debugf("Device is trusted for user %s through the legacy cookie, skipping OTP", user.getId());
                setAcr(context, ACR_EMAIL_OTP_TRUSTED_DEVICE);
                context.success();
                return;
            }
        }

        // Check IP trust (second priority)
        if (shouldApplyTrust && ConfigHelper.isIpTrustEnabled(context)) {
            String clientIp = getClientIpAddress(context);
            if (clientIp != null) {
                // Hash the IP for privacy-preserving lookup
                String hashedIp = hashIpAddress(realm, clientIp);
                TrustStore trustStore = getTrustStore(context);
                if (trustStore != null && trustStore.isIpTrusted(realm, user, hashedIp)) {
                    logger.debugf("IP is trusted for user %s, skipping OTP", user.getId());
                    // Refresh the rolling expiration
                    long newExpiresAt = (System.currentTimeMillis() / 1000) + ConfigHelper.getIpTrustDurationSeconds(context);
                    trustStore.refreshIpTrust(realm, user, hashedIp, newExpiresAt);
                    setAcr(context, ACR_EMAIL_OTP_TRUSTED_IP);
                    context.success();
                    return;
                }
            }
        }

        // No trust found, require OTP
        boolean issued = this.generateOtp(context, false);

        context.challenge(
            this.buildOtpForm(context, issued ? null : ISSUANCE_LIMIT_MESSAGE_KEY, null)
        );
    }

    private void storeTrustEntries(AuthenticationFlowContext context, MultivaluedMap<String, String> inputData) {
        UserModel user = context.getUser();
        RealmModel realm = context.getRealm();
        TrustStore trustStore = getTrustStore(context);

        if (trustStore == null) {
            logger.warn("TrustStore provider not available, cannot store trust entries");
            return;
        }

        long now = System.currentTimeMillis() / 1000;

        // Store IP trust if enabled
        if (ConfigHelper.isIpTrustEnabled(context)) {
            String clientIp = getClientIpAddress(context);
            if (clientIp != null) {
                // Hash IP for privacy-preserving storage
                String hashedIp = hashIpAddress(realm, clientIp);
                long expiresAt = now + ConfigHelper.getIpTrustDurationSeconds(context);
                trustStore.trustIp(realm, user, hashedIp, expiresAt);
                logger.debugf("Stored IP trust for user %s", user.getId());
            }
        }

        // Store device trust if enabled AND checkbox was checked
        if (ConfigHelper.isDeviceTrustEnabled(context)) {
            String trustDevice = inputData.getFirst(OTP_FORM_TRUST_DEVICE_NAME);
            if ("true".equals(trustDevice)) {
                String deviceToken = UUID.randomUUID().toString();
                long durationSeconds = ConfigHelper.getDeviceTrustDurationSeconds(context);
                long expiresAt = (durationSeconds == 0) ? 0 : now + durationSeconds;

                // Store the unsigned token in database
                trustStore.trustDevice(realm, user, deviceToken, expiresAt);

                // Sign the token before putting in cookie
                String signedToken = signDeviceToken(context.getSession(), realm, deviceToken);
                if (signedToken != null) {
                    setDeviceTrustCookie(context, deviceTrustCookieName(realm, user), signedToken, durationSeconds);
                } else {
                    logger.warn("Could not sign device token, device trust cookie not set");
                }
                logger.debugf("Stored device trust for user %s", user.getId());
            }
        }
    }

    private TrustStore getTrustStore(AuthenticationFlowContext context) {
        try {
            return context.getSession().getProvider(TrustStore.class);
        } catch (Exception e) {
            logger.warn("Failed to get TrustStore provider", e);
            return null;
        }
    }

    private String getClientIpAddress(AuthenticationFlowContext context) {
        // Use Keycloak's ClientConnection which respects proxy configuration
        // (KC_PROXY=edge, KC_PROXY=passthrough, etc.)
        try {
            return context.getConnection().getRemoteAddr();
        } catch (Exception e) {
            logger.warn("Could not determine client IP address", e);
            return null;
        }
    }

    /**
     * Hashes an IP address using SHA-256 with realm ID as salt.
     * Uses Keycloak's HashUtils for the hash computation.
     */
    private String hashIpAddress(RealmModel realm, String ipAddress) {
        if (ipAddress == null || ipAddress.isEmpty()) {
            return null;
        }
        // Use realm ID as salt for domain separation
        String saltedInput = realm.getId() + ":" + ipAddress;
        return HashUtils.sha256UrlEncodedHash(saltedInput, StandardCharsets.UTF_8);
    }

    /**
     * Signs a device token using RSA-SHA256 with Keycloak's managed key.
     * Uses Keycloak's key management for signing. RS256 keys are always
     * available in Keycloak realms (used for JWT signing).
     * Returns format: token.signature
     */
    private String signDeviceToken(KeycloakSession session, RealmModel realm, String token) {
        try {
            // Get the active RS256 key from Keycloak's key management (always available)
            KeyWrapper key = session.keys().getActiveKey(realm, KeyUse.SIG, Algorithm.RS256.name());

            if (key == null || key.getPrivateKey() == null) {
                logger.error("No RS256 signing key available in realm - this should not happen");
                return null;
            }

            // Sign using RSA-SHA256
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initSign((PrivateKey) key.getPrivateKey());
            signature.update(token.getBytes(StandardCharsets.UTF_8));
            byte[] signatureBytes = signature.sign();

            return token + "." + Base64Url.encode(signatureBytes);
        } catch (Exception e) {
            logger.warn("Failed to sign device token", e);
            return null;
        }
    }

    /**
     * Verifies a signed device token using RSA-SHA256.
     * Tries all available RS256 keys (active and passive) to handle key rotation -
     * tokens signed with rotated keys can still be verified.
     * Returns the original token if valid, null if invalid.
     */
    private String verifyDeviceToken(KeycloakSession session, RealmModel realm, String signedToken) {
        if (signedToken == null || !signedToken.contains(".")) {
            return null;
        }

        int separatorIndex = signedToken.lastIndexOf(".");
        if (separatorIndex <= 0) {
            return null;
        }

        String token = signedToken.substring(0, separatorIndex);
        String signatureBase64 = signedToken.substring(separatorIndex + 1);

        try {
            byte[] signatureBytes = Base64Url.decode(signatureBase64);

            // Get all RS256 keys (active and passive) for verification
            // This handles key rotation - old tokens signed with rotated keys can still be verified
            List<KeyWrapper> keys = session.keys().getKeysStream(realm, KeyUse.SIG, Algorithm.RS256.name())
                .filter(k -> k.getStatus().isEnabled() && k.getPublicKey() != null)
                .toList();

            if (keys.isEmpty()) {
                logger.error("No RS256 keys available for verification");
                return null;
            }

            // Try each key (handles key rotation)
            for (KeyWrapper key : keys) {
                try {
                    Signature signature = Signature.getInstance("SHA256withRSA");
                    signature.initVerify((PublicKey) key.getPublicKey());
                    signature.update(token.getBytes(StandardCharsets.UTF_8));

                    if (signature.verify(signatureBytes)) {
                        return token;
                    }
                } catch (Exception e) {
                    // Try next key
                    logger.debugf("Verification with key %s failed, trying next", key.getKid());
                }
            }

            logger.debug("Device token signature verification failed - no matching key");
        } catch (Exception e) {
            logger.debug("Token verification failed", e);
        }

        return null;
    }

    /**
     * One cookie per realm and user, so several accounts can trust the same browser.
     */
    static String deviceTrustCookieName(RealmModel realm, UserModel user) {
        String hash = HexFormat.of().formatHex(
            HashUtils.hash("SHA-256", (realm.getId() + ":" + user.getId()).getBytes(StandardCharsets.UTF_8))
        );
        return DEVICE_TRUST_COOKIE_NAME + "_" + hash.substring(0, 16);
    }

    String getCookieValue(AuthenticationFlowContext context, String cookieName) {
        Map<String, Cookie> cookies = context.getHttpRequest().getHttpHeaders().getCookies();
        if (cookies != null) {
            Cookie cookie = cookies.get(cookieName);
            if (cookie != null) {
                return cookie.getValue();
            }
        }
        return null;
    }

    /**
     * Accepts the shared cookie set by earlier versions when it belongs to this user, and moves it
     * to the per-user cookie. A legacy cookie of another account is left as it is.
     */
    boolean migrateLegacyDeviceTrustCookie(AuthenticationFlowContext context, String cookieName) {
        String signedToken = getCookieValue(context, DEVICE_TRUST_COOKIE_NAME);
        if (signedToken == null) {
            return false;
        }

        RealmModel realm = context.getRealm();
        String deviceToken = verifyDeviceToken(context.getSession(), realm, signedToken);
        TrustStore trustStore = getTrustStore(context);
        if (deviceToken == null || trustStore == null) {
            return false;
        }

        Long expiresAt = trustStore.getDeviceTrustExpiresAt(realm, context.getUser(), deviceToken);
        if (expiresAt == null) {
            return false;
        }

        // 0 keeps the trust permanent, otherwise the cookie lasts as long as the trusted device
        long durationSeconds = expiresAt == 0 ? 0 : Math.max(1, expiresAt - System.currentTimeMillis() / 1000);
        setDeviceTrustCookie(context, cookieName, signedToken, durationSeconds);
        expireLegacyDeviceTrustCookie(context);

        return true;
    }

    private void setDeviceTrustCookie(AuthenticationFlowContext context, String cookieName, String deviceToken, long durationSeconds) {
        // Calculate max age
        int maxAge;
        if (durationSeconds == 0) {
            // Permanent: set to ~10 years
            maxAge = 10 * 365 * 24 * 60 * 60;
        } else {
            maxAge = (int) durationSeconds;
        }

        addCookieHeader(context, cookieName, deviceToken, deviceTrustCookiePath(context), maxAge);
        logger.debugf("Set device trust cookie for token %s with max-age %d", deviceToken, maxAge);
    }

    // Same realm path as Keycloak's own cookies, base path included
    String deviceTrustCookiePath(AuthenticationFlowContext context) {
        return AuthenticationManager.getRealmCookiePath(context.getRealm(), context.getUriInfo());
    }

    private void expireLegacyDeviceTrustCookie(AuthenticationFlowContext context) {
        addCookieHeader(context, DEVICE_TRUST_COOKIE_NAME, "", "/", 0);
    }

    private void addCookieHeader(AuthenticationFlowContext context, String name, String value, String path, int maxAge) {
        // Determine if we should use secure cookies (HTTPS)
        boolean secure = "https".equalsIgnoreCase(context.getUriInfo().getBaseUri().getScheme());

        // Build the Set-Cookie header value manually for maximum compatibility
        StringBuilder cookieBuilder = new StringBuilder();
        cookieBuilder.append(name).append("=").append(value);
        cookieBuilder.append("; Path=").append(path);
        cookieBuilder.append("; Max-Age=").append(maxAge);
        cookieBuilder.append("; HttpOnly");
        cookieBuilder.append("; SameSite=Lax");
        if (secure) {
            cookieBuilder.append("; Secure");
        }

        // Add the cookie header to the response
        context.getSession().getContext().getHttpResponse().addHeader("Set-Cookie", cookieBuilder.toString());
    }

    private void setAcr(AuthenticationFlowContext context, String acr) {
        context.getAuthenticationSession().setAuthNote("acr", acr);
    }

    private boolean shouldRequireOtp(AuthenticationFlowContext context) {
        RealmModel realm = context.getRealm();
        UserModel user = context.getUser();

        if (null == user) {
            return false;
        }

        String configuredRole = ConfigHelper.getRole(context);
        if (null != configuredRole && !configuredRole.isEmpty()) {
            RoleModel role = realm.getRole(configuredRole);
            if (null != role && user.hasRole(role) == ConfigHelper.getNegateRole(context)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Determines if trust (IP/device) should be applied based on flow configuration.
     * When "Trust Only When Sole Authenticator" is enabled (default), trust is skipped
     * if this authenticator is configured as ALTERNATIVE (meaning there are other options).
     */
    private boolean shouldApplyTrust(AuthenticationFlowContext context) {
        // If the setting is disabled, always apply trust
        if (!ConfigHelper.isTrustOnlyWhenSole(context)) {
            return true;
        }

        // If we're configured as ALTERNATIVE, don't apply trust
        // because the user explicitly chose this method over alternatives
        if (context.getExecution().isAlternative()) {
            logger.debug("Trust skipped: authenticator is alternative and trust-only-when-sole is enabled");
            return false;
        }

        return true;
    }

    @Override
    public boolean requiresUser() {
        return true;
    }

    @Override
    protected String disabledByBruteForceFieldError() {
        return OTP_FORM_CODE_INPUT_NAME;
    }

    @Override
    protected Response createLoginForm(LoginFormsProvider form) {
        return form.createForm(OTP_FORM_TEMPLATE_NAME);
    }

    private Response buildOtpForm(AuthenticationFlowContext context, String errorMessage, String field, Object... errorParameters) {
        LoginFormsProvider form = context.form();

        if (errorMessage != null) {
            if (field != null) {
                form.addError(errorParameters.length == 0
                    ? new org.keycloak.models.utils.FormMessage(field, errorMessage)
                    : new org.keycloak.models.utils.FormMessage(field, errorMessage, errorParameters));
            } else {
                form.setError(errorMessage, errorParameters);
            }
        }

        // Expose the recipient email and a masked variant so the form can
        // show where the OTP was sent (e.g. "Code sent to jo***@gm***.com").
        UserModel formUser = context.getUser();
        if (formUser != null) {
            String formEmail = formUser.getEmail();
            if (formEmail != null && !formEmail.isEmpty()) {
                form.setAttribute("email", formEmail);
                form.setAttribute("maskedEmail", maskEmail(formEmail));
            }
        }

        // Add device trust info to form if enabled
        boolean deviceTrustEnabled = ConfigHelper.isDeviceTrustEnabled(context);
        form.setAttribute("deviceTrustEnabled", deviceTrustEnabled);

        if (deviceTrustEnabled) {
            int trustDuration = ConfigHelper.getDeviceTrustDuration(context);
            boolean permanent = (trustDuration == 0);
            form.setAttribute("deviceTrustPermanent", permanent);

            if (!permanent) {
                TrustDurationInfo durationInfo = ConfigHelper.isDeviceTrustDurationInHours(context)
                    ? TrustDurationInfo.fromHours(trustDuration)
                    : TrustDurationInfo.fromDays(trustDuration);
                if (durationInfo != null) {
                    String lang = context.getSession().getContext().resolveLocale(context.getUser()).getLanguage();
                    form.setAttribute("trustDurationValue", durationInfo.getValue());
                    form.setAttribute("trustDurationUnitKey", durationInfo.getUnitMessageKey(lang));
                    // In Arabic, hide the number when value is 1 (uses singular form without numeral)
                    form.setAttribute("trustHideNumber", "ar".equals(lang) && durationInfo.getValue() == 1);
                }
            }
        }

        return form.createForm(OTP_FORM_TEMPLATE_NAME);
    }

    @Override
    public boolean configuredFor(AuthenticationFlowContext context, AuthenticatorConfigModel config) {
        RealmModel realm = context.getRealm();
        UserModel user = context.getUser();

        if (null == user) {
            return false;
        }

        String configuredRole = ConfigHelper.getRole(config);
        if (null != configuredRole && !configuredRole.isEmpty()) {
            RoleModel role = realm.getRole(configuredRole);
            if (null != role && user.hasRole(role) == ConfigHelper.getNegateRole(config)) {
                return false;
            }
        }

        return null != user.getEmail() && !user.getEmail().isEmpty();
    }

    @Override
    public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) {
        return user != null && user.getEmail() != null && !user.getEmail().isEmpty();
    }

    @Override
    public boolean areRequiredActionsEnabled(KeycloakSession session, RealmModel realm) {
        return false;
    }

    @Override
    public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) {
    }

    @Override
    public List<RequiredActionFactory> getRequiredActions(KeycloakSession session) {
        return null;
    }

    @Override
    public void close() {
    }

    /**
     * Makes sure a code is available, generating and emailing a new one if needed.
     *
     * @return false if a new code was needed but the per-user issuance limit refused it;
     *         any existing code is then left untouched
     */
    private boolean generateOtp(AuthenticationFlowContext context, boolean forceRegenerate) {
        // If the OTP is already set in the auth session and we are not forcing a regeneration, keep it,
        // unless it was sent to an address the user no longer has
        String existingOtp = context.getAuthenticationSession().getAuthNote(AUTH_NOTE_OTP_KEY);
        if (!forceRegenerate && existingOtp != null && !existingOtp.isEmpty() && !this.isOtpExpired(context) && !this.isOtpForAnotherEmail(context)) {
            return true;
        }

        // Every emailed code counts towards the limit: first send, resend and regenerate-on-expiry
        UserModel user = context.getUser();
        RealmModel realm = context.getRealm();
        int issuanceLimit = ConfigHelper.getIssuanceLimit(context);
        int issuanceWindow = ConfigHelper.getIssuanceLimitWindowSeconds(context);
        SingleUseObjectProvider store = null;
        String issuanceSlot = null;
        if (IssuanceLimiter.isEnabled(issuanceLimit, issuanceWindow)) {
            store = context.getSession().singleUseObjects();
            issuanceSlot = IssuanceLimiter.tryAcquire(store, realm, user, issuanceLimit, issuanceWindow);
            if (issuanceSlot == null) {
                // DEBUG only: the LOGIN_ERROR event already records each refusal, and requests at the
                // limit cost an attacker nothing, so a higher level would let them flood the log
                logger.debugf("Email OTP issuance limit reached for user %s in realm %s, no code sent", user.getId(), realm.getName());
                context.getEvent().user(user).error(EVENT_ERROR_ISSUANCE_LIMIT);
                return false;
            }
        }

        String alphabet = ConfigHelper.getOtpCodeAlphabet(context);
        int length = ConfigHelper.getOtpCodeLength(context);

        // Generate a random `length` character string based on the `alphabet`
        SecureRandom secureRandom = new SecureRandom();
        StringBuilder otpBuilder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            otpBuilder.append(alphabet.charAt(secureRandom.nextInt(alphabet.length())));
        }
        String otp = otpBuilder.toString();

        context.getAuthenticationSession().setAuthNote(AUTH_NOTE_OTP_CREATED_AT, String.valueOf(System.currentTimeMillis() / 1000));
        context.getAuthenticationSession().setAuthNote(AUTH_NOTE_OTP_KEY, otp);
        context.getAuthenticationSession().setAuthNote(AUTH_NOTE_OTP_EMAIL, user.getEmail());

        if (!this.sendGeneratedOtp(context) && issuanceSlot != null) {
            // Nothing reached the user, so give the slot back
            IssuanceLimiter.release(store, issuanceSlot);
        }

        return true;
    }

    /**
     * @return true if the email was sent; on failure the error challenge is already set
     */
    private boolean sendGeneratedOtp(AuthenticationFlowContext context) {
        // If the OTP is not set in the auth session, fail
        String otp = context.getAuthenticationSession().getAuthNote(AUTH_NOTE_OTP_KEY);
        if (null == otp || otp.isEmpty()) {
            logger.error("OTP is not set in the auth session.");

            context.getEvent().user(context.getUser()).error(Errors.INVALID_USER_CREDENTIALS);
            context.failureChallenge(
                AuthenticationFlowError.INTERNAL_ERROR,
                this.buildOtpForm(context, Messages.INTERNAL_SERVER_ERROR, null)
            );

            return false;
        }

        UserModel user = context.getUser();
        String email = user.getEmail();

        if (email == null || email.isEmpty()) {
            logger.error("User does not have an email address configured.");

            context.getEvent().user(user).error(Errors.INVALID_EMAIL);
            context.failureChallenge(
                AuthenticationFlowError.INVALID_USER,
                this.buildOtpForm(context, Messages.INVALID_EMAIL, null)
            );

            return false;
        }

        try {
            Map<String, Object> attributes = new HashMap<String, Object>();
            int ttlSeconds = ConfigHelper.getOtpLifetime(context);
            attributes.put("otp", otp);
            attributes.put("ttl", ttlSeconds);
            attributes.put("ttlMinutes", ttlSeconds / 60);
            // Expose the realm so templates can read realm-level attributes
            // (mirrors what login templates have access to).
            attributes.put("realm", context.getRealm());
            // Expose the client being logged into, so the email can tell the recipient
            // which application the code is for (mirrors the login templates' `client`).
            attributes.put("client", context.getAuthenticationSession().getClient());

            context.getSession()
                .getProvider(EmailTemplateProvider.class)
                .setRealm(context.getRealm())
                .setUser(user)
                .send(
                    OTP_EMAIL_SUBJECT_KEY,
                    OTP_EMAIL_TEMPLATE_NAME,
                    attributes
                );

            logger.debug("OTP email sent to " + user.getUsername());
            return true;
        } catch (Exception e) {
            logger.error("Failed to send OTP email", e);

            context.getEvent().user(user).error(Errors.EMAIL_SEND_FAILED);
            context.failureChallenge(
                AuthenticationFlowError.INTERNAL_ERROR,
                this.buildOtpForm(context, Messages.EMAIL_SENT_ERROR, null)
            );
            return false;
        }
    }

    /**
     * Claims the right to resend the current code, so that concurrent resends of the same code
     * (e.g. a double click) email only one new code. Always allowed without a cooldown or a code.
     */
    private boolean claimResend(AuthenticationFlowContext context, int cooldownSeconds, String otpCreatedAt) {
        if (cooldownSeconds <= 0 || otpCreatedAt == null || otpCreatedAt.isEmpty()) {
            return true;
        }

        return IssuanceLimiter.tryClaimResend(
            context.getSession().singleUseObjects(),
            context.getAuthenticationSession(),
            otpCreatedAt,
            cooldownSeconds
        );
    }

    /**
     * Gives back a claim taken by {@link #claimResend} whose resend sent no code.
     */
    private void releaseResend(AuthenticationFlowContext context, int cooldownSeconds, String otpCreatedAt) {
        if (cooldownSeconds <= 0 || otpCreatedAt == null || otpCreatedAt.isEmpty()) {
            return;
        }

        IssuanceLimiter.releaseResend(
            context.getSession().singleUseObjects(),
            context.getAuthenticationSession(),
            otpCreatedAt
        );
    }

    /**
     * Masks an email address for safe display in the OTP form. Keeps the first
     * two characters of the local part and of the domain (excluding TLD),
     * replacing the rest with "***". The TLD is preserved when the domain
     * contains a dot. Example: "john.doe@gmail.com" -> "jo***@gm***.com".
     * Malformed input (null, empty, missing "@", empty local or domain) is
     * returned unchanged.
     */
    private static String maskEmail(String email) {
        if (email == null || email.isEmpty()) {
            return email;
        }
        int atIndex = email.indexOf('@');
        if (atIndex < 0) {
            return email;
        }
        String local = email.substring(0, atIndex);
        String domain = email.substring(atIndex + 1);
        if (local.isEmpty() || domain.isEmpty()) {
            return email;
        }

        String maskedLocal = local.substring(0, Math.min(2, local.length())) + "***";

        String maskedDomain;
        int lastDotIndex = domain.lastIndexOf('.');
        if (lastDotIndex < 0) {
            maskedDomain = domain.substring(0, Math.min(2, domain.length())) + "***";
        } else {
            String preTld = domain.substring(0, lastDotIndex);
            String tld = domain.substring(lastDotIndex + 1);
            maskedDomain = preTld.substring(0, Math.min(2, preTld.length())) + "***." + tld;
        }

        return maskedLocal + "@" + maskedDomain;
    }

    /**
     * The resend cooldown that applies: the configured one, but never longer than the code
     * lifetime, since once the current code has expired there is nothing to protect.
     */
    static int effectiveResendCooldown(int cooldownSeconds, int codeLifetimeSeconds) {
        return codeLifetimeSeconds > 0 ? Math.min(cooldownSeconds, codeLifetimeSeconds) : cooldownSeconds;
    }

    /**
     * Seconds left before a resend is allowed, or 0 if it is allowed now.
     * The current code's creation time is the clock; with no code yet there is no cooldown.
     *
     * @param cooldownSeconds the effective cooldown, see {@link #effectiveResendCooldown}
     */
    static long resendCooldownRemaining(int cooldownSeconds, String otpCreatedAt, long nowSeconds) {
        if (cooldownSeconds <= 0 || otpCreatedAt == null || otpCreatedAt.isEmpty()) {
            return 0;
        }

        long createdAt;
        try {
            createdAt = Long.parseLong(otpCreatedAt);
        } catch (NumberFormatException e) {
            return 0;
        }

        return Math.max(0, createdAt + cooldownSeconds - nowSeconds);
    }

    /**
     * Message key for the resend cooldown error, with the plural form matching the
     * number of seconds in the given language (e.g. "errorResendCooldownEmailOtpMany").
     */
    static String resendCooldownMessageKey(long seconds, String lang) {
        int n = (int) Math.min(seconds, Integer.MAX_VALUE);
        return RESEND_COOLDOWN_MESSAGE_KEY_PREFIX + PluralRules.getCategory(n, lang);
    }

    /**
     * Whether the current code was sent to an address other than the user's current one. Such a code
     * proves nothing about the current address, so it must neither sign the user in nor verify it.
     */
    private boolean isOtpForAnotherEmail(AuthenticationFlowContext context) {
        return !Objects.equals(
            context.getAuthenticationSession().getAuthNote(AUTH_NOTE_OTP_EMAIL),
            context.getUser().getEmail()
        );
    }

    private boolean isOtpExpired(AuthenticationFlowContext context) {
        int lifetime = ConfigHelper.getOtpLifetime(context);
        long createdAt = Long.parseLong(context.getAuthenticationSession().getAuthNote(AUTH_NOTE_OTP_CREATED_AT));
        long now = System.currentTimeMillis() / 1000;

        return ((now - lifetime) > createdAt);
    }
}
