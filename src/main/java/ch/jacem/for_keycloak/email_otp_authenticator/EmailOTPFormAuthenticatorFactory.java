package ch.jacem.for_keycloak.email_otp_authenticator;

import java.util.Arrays;
import java.util.List;

import org.keycloak.Config.Scope;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.AuthenticatorFactory;
import org.keycloak.models.AuthenticationExecutionModel.Requirement;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.models.credential.OTPCredentialModel;
import org.keycloak.provider.ProviderConfigProperty;

public class EmailOTPFormAuthenticatorFactory implements AuthenticatorFactory {
    public final static String PROVIDER_ID = "email-otp-form";
    private final static EmailOTPFormAuthenticator SINGLETON = new EmailOTPFormAuthenticator();

    public static final String SETTINGS_KEY_USER_ROLE = "user-role";
    public static final String SETTINGS_DEFAULT_VALUE_USER_ROLE = null;
    public static final String SETTINGS_KEY_NEGATE_USER_ROLE = "negate-user-role";
    public static final boolean SETTINGS_DEFAULT_VALUE_NEGATE_USER_ROLE = false;
    public static final String SETTINGS_KEY_CODE_ALPHABET = "code-alphabet";
    public static final String SETTINGS_DEFAULT_VALUE_CODE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"; // Removed 0, 1, I, O to avoid confusion
    public static final String SETTINGS_KEY_CODE_LENGTH = "code-length";
    public static final int SETTINGS_DEFAULT_VALUE_CODE_LENGTH = 6;
    public static final String SETTINGS_KEY_CODE_LIFETIME = "code-lifetime";
    public static final int SETTINGS_DEFAULT_VALUE_CODE_LIFETIME = 600; // 10 minutes

    // IP Trust settings
    public static final String SETTINGS_KEY_IP_TRUST_ENABLED = "ip-trust-enabled";
    public static final boolean SETTINGS_DEFAULT_VALUE_IP_TRUST_ENABLED = false;
    public static final String SETTINGS_KEY_IP_TRUST_DURATION = "ip-trust-duration";
    public static final int SETTINGS_DEFAULT_VALUE_IP_TRUST_DURATION = 60; // 60 minutes

    // Device Trust settings
    public static final String SETTINGS_KEY_DEVICE_TRUST_ENABLED = "device-trust-enabled";
    public static final boolean SETTINGS_DEFAULT_VALUE_DEVICE_TRUST_ENABLED = false;
    public static final String SETTINGS_KEY_DEVICE_TRUST_DURATION = "device-trust-duration";
    public static final int SETTINGS_DEFAULT_VALUE_DEVICE_TRUST_DURATION = 365; // 365 days (1 year)
    public static final String SETTINGS_KEY_DEVICE_TRUST_DURATION_UNIT = "device-trust-duration-unit";
    public static final String DEVICE_TRUST_DURATION_UNIT_DAYS = "days";
    public static final String DEVICE_TRUST_DURATION_UNIT_HOURS = "hours";
    public static final String SETTINGS_DEFAULT_VALUE_DEVICE_TRUST_DURATION_UNIT = DEVICE_TRUST_DURATION_UNIT_DAYS;

    // Trust behavior settings
    public static final String SETTINGS_KEY_TRUST_ONLY_WHEN_SOLE = "trust-only-when-sole";
    public static final boolean SETTINGS_DEFAULT_VALUE_TRUST_ONLY_WHEN_SOLE = true;

    // Issuance limit settings
    public static final String SETTINGS_KEY_RESEND_COOLDOWN = "resend-cooldown";
    public static final int SETTINGS_DEFAULT_VALUE_RESEND_COOLDOWN = 0; // disabled
    public static final String SETTINGS_KEY_ISSUANCE_LIMIT = "issuance-limit";
    public static final int SETTINGS_DEFAULT_VALUE_ISSUANCE_LIMIT = 0; // disabled
    public static final String SETTINGS_KEY_ISSUANCE_LIMIT_WINDOW = "issuance-limit-window";
    public static final int SETTINGS_DEFAULT_VALUE_ISSUANCE_LIMIT_WINDOW = 900; // 15 minutes

    @Override
    public Authenticator create(KeycloakSession session) {
        return SINGLETON;
    }

    @Override
    public void init(Scope config) {}

    @Override
    public void postInit(KeycloakSessionFactory factory) {}

    @Override
    public void close() {}

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getReferenceCategory() {
        // Must be one of the categories Keycloak's DefaultBruteForceProtector
        // accepts (ALLOWED_AUTHENTICATION_CATEGORIES); otherwise failed OTP
        // submissions are never counted and brute-force protection stays
        // disengaged.
        return OTPCredentialModel.TYPE;
    }

    @Override
    public boolean isConfigurable() {
        return true;
    }

    @Override
    public boolean isUserSetupAllowed() {
        return false;
    }

    @Override
    public Requirement[] getRequirementChoices() {
        return REQUIREMENT_CHOICES;
    }

    @Override
    public String getDisplayType() {
        return "Email OTP Form";
    }

    @Override
    public String getHelpText() {
        return "Validates a OTP sent over email on a separate OTP form.";
    }

    private static ProviderConfigProperty deviceTrustDurationUnitProperty() {
        ProviderConfigProperty property = new ProviderConfigProperty(
            SETTINGS_KEY_DEVICE_TRUST_DURATION_UNIT,
            "Device Trust Duration Unit",
            "The unit of the Device Trust Duration: days or hours (Default: days).",
            ProviderConfigProperty.LIST_TYPE,
            SETTINGS_DEFAULT_VALUE_DEVICE_TRUST_DURATION_UNIT
        );
        property.setOptions(Arrays.asList(DEVICE_TRUST_DURATION_UNIT_DAYS, DEVICE_TRUST_DURATION_UNIT_HOURS));
        return property;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return Arrays.asList(
            new ProviderConfigProperty(
                SETTINGS_KEY_USER_ROLE,
                "User Role",
                "The OTP will only be required for users with this role. Leave empty to require OTP for all users. Check the 'Negate User Role' option to require OTP for all users except those with this role.",
                ProviderConfigProperty.ROLE_TYPE,
                SETTINGS_DEFAULT_VALUE_USER_ROLE
            ),
            new ProviderConfigProperty(
                SETTINGS_KEY_NEGATE_USER_ROLE,
                "Negate User Role",
                "If checked, the OTP will be required for all users except those with the specified role.",
                ProviderConfigProperty.BOOLEAN_TYPE,
                String.valueOf(SETTINGS_DEFAULT_VALUE_NEGATE_USER_ROLE)
            ),
            new ProviderConfigProperty(
                SETTINGS_KEY_CODE_ALPHABET,
                "Code Alphabet",
                "The alphabet used to generate the code.",
                ProviderConfigProperty.STRING_TYPE,
                SETTINGS_DEFAULT_VALUE_CODE_ALPHABET
            ),
            new ProviderConfigProperty(
                SETTINGS_KEY_CODE_LENGTH,
                "Code Length",
                "The length of the generated code.",
                // Using STRING_TYPE to keep compatibility with older versions of Keycloak, need to cast this to int
                ProviderConfigProperty.STRING_TYPE,
                String.valueOf(SETTINGS_DEFAULT_VALUE_CODE_LENGTH)
            ),
            new ProviderConfigProperty(
                SETTINGS_KEY_CODE_LIFETIME,
                "Code Lifetime",
                "The number of seconds the code would remain valid (Default: 600s = 10min).",
                // Using STRING_TYPE to keep compatibility with older versions of Keycloak, need to cast this to int
                ProviderConfigProperty.STRING_TYPE,
                String.valueOf(SETTINGS_DEFAULT_VALUE_CODE_LIFETIME)
            ),
            // IP Trust settings
            new ProviderConfigProperty(
                SETTINGS_KEY_IP_TRUST_ENABLED,
                "Enable IP Trust",
                "If enabled, users won't be asked for OTP again from the same IP address within the trust duration (rolling window).",
                ProviderConfigProperty.BOOLEAN_TYPE,
                String.valueOf(SETTINGS_DEFAULT_VALUE_IP_TRUST_ENABLED)
            ),
            new ProviderConfigProperty(
                SETTINGS_KEY_IP_TRUST_DURATION,
                "IP Trust Duration (minutes)",
                "The number of minutes an IP address remains trusted. Each successful login refreshes this window (Default: 60 = 1 hour).",
                ProviderConfigProperty.STRING_TYPE,
                String.valueOf(SETTINGS_DEFAULT_VALUE_IP_TRUST_DURATION)
            ),
            // Device Trust settings
            new ProviderConfigProperty(
                SETTINGS_KEY_DEVICE_TRUST_ENABLED,
                "Enable Device Trust",
                "If enabled, users can opt-in to trust their device via a checkbox on the OTP form.",
                ProviderConfigProperty.BOOLEAN_TYPE,
                String.valueOf(SETTINGS_DEFAULT_VALUE_DEVICE_TRUST_ENABLED)
            ),
            new ProviderConfigProperty(
                SETTINGS_KEY_DEVICE_TRUST_DURATION,
                "Device Trust Duration",
                "How long a device remains trusted, in the Device Trust Duration Unit. Set to 0 for permanent trust (Default: 365 days = 1 year).",
                ProviderConfigProperty.STRING_TYPE,
                String.valueOf(SETTINGS_DEFAULT_VALUE_DEVICE_TRUST_DURATION)
            ),
            deviceTrustDurationUnitProperty(),
            // Trust behavior settings
            new ProviderConfigProperty(
                SETTINGS_KEY_TRUST_ONLY_WHEN_SOLE,
                "Trust Only When Sole Authenticator",
                "If enabled, IP/device trust only applies when email OTP is the only authenticator (not alternative with other methods). When disabled, trust applies regardless of flow configuration.",
                ProviderConfigProperty.BOOLEAN_TYPE,
                String.valueOf(SETTINGS_DEFAULT_VALUE_TRUST_ONLY_WHEN_SOLE)
            ),
            // Issuance limit settings
            new ProviderConfigProperty(
                SETTINGS_KEY_RESEND_COOLDOWN,
                "Resend Cooldown (seconds)",
                "Minimum number of seconds between the current code being sent and a resend being allowed. Resends within the cooldown are refused and the current code stays valid; once the code has expired it can always be replaced. Set to 0 to disable (Default: 0).",
                ProviderConfigProperty.STRING_TYPE,
                String.valueOf(SETTINGS_DEFAULT_VALUE_RESEND_COOLDOWN)
            ),
            new ProviderConfigProperty(
                SETTINGS_KEY_ISSUANCE_LIMIT,
                "Max Codes per User",
                "Maximum number of codes emailed to a user within the issuance window, counted across all login attempts, including ones started by someone else. Once reached, no further codes are sent until the window allows it. At most 100. Set to 0 to disable (Default: 0).",
                ProviderConfigProperty.STRING_TYPE,
                String.valueOf(SETTINGS_DEFAULT_VALUE_ISSUANCE_LIMIT)
            ),
            new ProviderConfigProperty(
                SETTINGS_KEY_ISSUANCE_LIMIT_WINDOW,
                "Issuance Window (seconds)",
                "The sliding window, in seconds, over which 'Max Codes per User' is counted (Default: 900s = 15min).",
                ProviderConfigProperty.STRING_TYPE,
                String.valueOf(SETTINGS_DEFAULT_VALUE_ISSUANCE_LIMIT_WINDOW)
            )
        );
    }
}
