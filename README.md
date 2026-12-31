# ✉️ Keycloak Email OTP Authenticator ![GitHub release (latest by date)](https://img.shields.io/github/v/release/for-keycloak/email-otp-authenticator)

A custom authentication SPI for Keycloak that provides an Email-based One-Time Password (OTP) step in the authentication flow. This authenticator sends a time-limited OTP code to the user's email address and validates it.


## Features

- Sends OTP codes via email using Keycloak's email service
- Configurable OTP code format (length and character set)
- Configurable expiration time
- Supports resending of codes
- **Issuance Limits**: Optional resend cooldown and per-user cap on emailed codes
- **IP Trust**: Automatically remember trusted IP addresses to skip OTP (rolling window)
- **Device Trust**: User opt-in to remember trusted devices via cookie
- Internationalization support for multiple languages
- Compatible with multiple Keycloak versions


## Configuration

The authenticator provides the following configuration options:

### Basic Settings

- **User Role**: Only applies the authenticator to users with this role (default: `<null>`)
- **Negate User Role**: Applies the authenticator to users without the selected role, inverting the condition (default: `false`)
- **Code Length**: Length of the generated OTP code (default: `6`)
- **Code Alphabet**: Characters used for generating the code (default: `23456789ABCDEFGHJKLMNPQRSTUVWXYZ`)
- **Code Expiration**: Time in seconds before the code expires (default: `600` = 10 minutes)

### IP Trust Settings

- **Enable IP Trust**: If enabled, users won't be asked for OTP again from the same IP address within the trust duration (default: `false`)
- **IP Trust Duration (minutes)**: The number of minutes an IP address remains trusted. Each successful login refreshes this window - this is a rolling expiration (default: `60` = 1 hour)

### Device Trust Settings

- **Enable Device Trust**: If enabled, users can opt-in to trust their device via a checkbox on the OTP form (default: `false`)
- **Device Trust Duration**: How long a device remains trusted, in the unit below. Set to `0` for permanent trust (default: `365` = 1 year)
- **Device Trust Duration Unit**: `days` or `hours`, for durations shorter than a day such as a working day of `8` hours (default: `days`)

### Trust Behavior Settings

- **Trust Only When Sole Authenticator**: If enabled, IP/device trust only applies when email OTP is the only authenticator (not alternative with other methods). When disabled, trust applies regardless of flow configuration (default: `true`)

### Issuance Limit Settings

- **Resend Cooldown (seconds)**: Minimum time between the current code being sent and a resend being allowed. Never longer than the code lifetime, so an expired code can always be replaced. Set to `0` to disable (default: `0`)
- **Max Codes per User**: Maximum number of codes emailed to a user within the issuance window, across all login attempts, at most `100`. Set to `0` to disable (default: `0`)
- **Issuance Window (seconds)**: The sliding window over which **Max Codes per User** is counted (default: `900` = 15 minutes)


## How Trust Features Work

### IP Trust (Rolling Window)

When IP Trust is enabled, the authenticator remembers which IP addresses have successfully completed OTP verification. On subsequent logins from the same IP within the trust duration, OTP is skipped automatically.

**Key characteristics:**
- **Automatic**: No user action required
- **Rolling expiration**: Each successful login (with or without OTP) refreshes the trust window
- **Network-wide**: Works across all devices on the same network/IP

**Example with 60-minute duration:**

| Time | IP | Trust State | Action | New Expiration |
|------|-----|-------------|--------|----------------|
| 09:00 | 192.168.1.1 | None | OTP required ✓ | 10:00 |
| 09:45 | 192.168.1.1 | Valid | OTP skipped | 10:45 |
| 10:30 | 192.168.1.1 | Valid | OTP skipped | 11:30 |
| 11:35 | 192.168.1.1 | Expired | OTP required ✓ | 12:35 |

### Device Trust (User Opt-in)

When Device Trust is enabled, a checkbox appears on the OTP form allowing users to remember their device. If checked, a secure cookie is stored, and future logins from that device/browser skip OTP.

**Key characteristics:**
- **Opt-in**: User must explicitly check the checkbox
- **Device-specific**: Uses a secure cookie (HttpOnly, Secure, SameSite=Lax)
- **Per user and realm**: Each account gets its own cookie, scoped to its realm, so several accounts can trust the same browser. Cookies set by earlier versions keep working and are moved over at the next login
- **Priority**: Device trust takes priority over IP trust when both are enabled

### ACR (Authentication Context Class Reference) Values

The authenticator sets different ACR values based on how authentication was completed:

| ACR Value | Description |
|-----------|-------------|
| `email-otp` | User entered a valid OTP code |
| `email-otp-trusted-ip` | OTP was skipped due to trusted IP |
| `email-otp-trusted-device` | OTP was skipped due to trusted device |

These ACR values can be used by applications to understand the authentication strength and make authorization decisions accordingly.


## Limiting How Often Codes Are Emailed

Without limits, anyone who knows a user's username or email address can make Keycloak email that user a new code on every login attempt and every click on "Resend email". Codes only reach the owner's inbox, so nothing is disclosed, but the flood of mail is a nuisance to the user and can hurt the reputation of your sending domain. Both limits are disabled by default.

**Resend Cooldown** applies within one login attempt. A resend within the cooldown of the current code being sent is refused: no email is sent, the form asks the user to wait for the remaining seconds, and the current code stays valid. Concurrent resends of the same code, such as a double click, send only one email. The cooldown never outlasts the code lifetime, so once the code has expired it can be replaced straight away. After the cooldown, resend works as before and emails a fresh code.

**Max Codes per User** applies across all login attempts. Every emailed code counts: the first code of a login, each resend, and the new code sent when an expired code is submitted. Once a user has been sent the maximum number of codes within the window, no further code is emailed until the oldest one falls out of the window. The form then shows a generic "too many codes requested, try again later" message. A code whose email could not be sent does not count. The count is kept in Keycloak's clustered single-use object store (the one behind action tokens), so it holds across cluster nodes, expires on its own, and needs no database changes.

**Trade-off: the limit can be used to block email codes.** Codes requested by anyone count towards the user's limit, including login attempts started by anyone who can reach the email code step for that user, for example by knowing the username in a flow where the code is the only factor. Such a person can use up the limit and keep the user from receiving codes until the window allows it; there is no admin action to reset the count early. Choose the limit with this in mind. It is the price of capping the flood, and it is bounded: it never locks the account itself (see below), and other authenticators in the flow keep working.

Neither limit locks the account: a refused request does not count as a failed login for brute-force detection, does not disable the user, and leaves any code already sent valid. Submitting a code after the limit refused to send one is not counted as a failed login either; a code is sent instead if the limit now allows it.

If the single-use object store cannot be reached, the limit fails closed: no code is sent and the user sees the "too many codes" message. With Keycloak's embedded cache the cause is logged as a warning; an external (remote) cache reports such failures only at Keycloak's own `DEBUG` level.

Each refused request records one `LOGIN_ERROR` event, with the error `email_otp_resend_cooldown` or `email_otp_issuance_limit`, so refusals show up in the realm's login events and in any event listener. They are logged at `DEBUG` only, so requests at the limit can't flood the server log.

**Recommended values:**

| Setting | Value |
|---------|-------|
| Resend Cooldown (seconds) | `60` |
| Max Codes per User | `5` |
| Issuance Window (seconds) | `900` (15 minutes) |

Raise **Max Codes per User** if your users routinely sign in from several devices or apps in quick succession, since each login counts.


## Customizing the OTP email template

The plugin sends the OTP email through Keycloak's standard `EmailTemplateProvider` using the FreeMarker template `otp-email.ftl` (both `html/` and `text/` variants are supported). You can override these templates in your own email theme.

The FreeMarker model exposes the following variables on top of what Keycloak adds by default (`user`, `realmName`, `url`, `msg`, `properties`, `locale`):

| Variable | Type | Description |
|----------|------|-------------|
| `otp` | `String` | The generated one-time code |
| `ttl` | `int` | Code lifetime in seconds |
| `ttlMinutes` | `int` | Code lifetime in minutes (`ttl / 60`) |
| `realm` | `RealmModel` | The current realm. Useful to read realm-level attributes for branding (e.g., `${realm.attributes['_brandPrimary']!'#000'}`), mirroring what login templates have access to. |
| `client` | `ClientModel` | The client being logged into. Useful to tell the recipient which application the code is for (e.g., `${(client.name)!client.clientId}`), mirroring what login templates have access to. |


## Customizing the OTP entry form

The OTP entry form is rendered from the FreeMarker template `login-email-otp.ftl`. You can override it in your own login theme. On top of the standard Keycloak login template variables, the form receives:

| Variable | Type | Description |
|----------|------|-------------|
| `email` | `String` | The recipient's email address. |
| `maskedEmail` | `String` | The recipient's email with the local part and pre-TLD domain part masked, e.g. `jo***@gm***.com`. Useful for showing the destination on the form without leaking the full address. |

Both are set only when the authenticated user has a non-empty email; templates should guard with FreeMarker defaults (e.g. `${maskedEmail!''}`) to stay safe.


## Installation

### Option 1: Using Docker

Add the following to your Dockerfile:

```dockerfile
# Download and install the authenticator
ARG EMAIL_OTP_AUTHENTICATOR_VERSION="v1.9.2" # x-release-please-version
ARG EMAIL_OTP_AUTHENTICATOR_KC_VERSION="26.8.4"
ADD https://github.com/for-keycloak/email-otp-authenticator/releases/download/${EMAIL_OTP_AUTHENTICATOR_VERSION}/email-otp-authenticator-${EMAIL_OTP_AUTHENTICATOR_VERSION}-kc-${EMAIL_OTP_AUTHENTICATOR_KC_VERSION}.jar \
    /opt/keycloak/providers/email-otp-authenticator.jar
```

### Option 2: Manual Installation

1. Download the JAR file from the [releases page](https://github.com/for-keycloak/email-otp-authenticator/releases)
2. Copy it to the `providers` directory of your Keycloak installation


## Local Development

### Prerequisites

- [Just](https://github.com/casey/just)
- Docker & Docker Compose (optional, for testing)

### Building

Using just:
```bash
# Build for the default Keycloak version (26.8.4)
just build

# Build for a specific Keycloak version
just build-version 26.3.5
```


### Testing with Docker Compose

A docker-compose configuration is provided for testing, which includes:

- Keycloak server with the authenticator installed (accessible at http://localhost:8080)
- MailPit for email testing (accessible at http://localhost:8025)

Start the environment:
```bash
just build # Builds the authenticator
just up    # Starts Keycloak with the authenticator
```

```bash
# You can use admin/admin as the default credentials
# You SHOULD configure the mail settings in the realm you want to test
# - Set the server to `mailpit`
# - Set the port to `1025`

# The user you want to test with MUST have their `email` address set
```

```bash
just down  # Stops the environment
```

Access:
- Keycloak: http://localhost:8080 (admin/admin)
- MailPit: http://localhost:8025 (to view sent emails)


## Supported Keycloak Versions

The authenticator is built and tested with multiple Keycloak versions:

- 26.8.4 (default)
- 26.7.5
- 26.6.4
- 26.5.7
- 26.4.7
- 26.3.5

While the builds differ slightly for each version, the core functionality remains the same. The version-specific builds ensure compatibility and proper integration with each Keycloak release.

To update the Keycloak versions (for example to finish a Dependabot bump):

- `just bump-keycloak-all`: move every supported minor to its latest patch, or only one with `just bump-keycloak-minor <minor>`
- `just bump-keycloak <old> <new>`: replace one exact version
- `just add-keycloak <new>`: add a new minor or major next to the existing ones and make it the default
- `just remove-keycloak <version>`: drop a version

CI fails while version references disagree with the `pom.xml` build profiles.


## Known Limitations

### Email OTP appears in "Try Another Way" for users without the required role

When using role-based filtering in an ALTERNATIVE flow alongside other 2FA methods (e.g., TOTP), Email OTP may still appear in Keycloak's "Try another way" selection list for users who don't have the required role. This is a Keycloak architectural limitation - the selection list is built using a different code path that doesn't fully respect our role filtering.

**Important:** Selecting Email OTP in this case will **not** bypass 2FA. The user will be redirected back to complete their other configured 2FA method (e.g., TOTP).

**Workaround:** If you need to completely hide Email OTP for certain users, use Keycloak's built-in **Condition - User Role** execution in a conditional subflow instead of the authenticator's role filtering option.


## License

This project is released under the [Unlicense](./UNLICENSE). This means you can copy, modify, publish, use, compile, sell, or distribute this software, either in source code form or as a compiled binary, for any purpose, commercial or non-commercial, and by any means.

### Why Unlicense?

We chose the Unlicense because we believe in giving back to the community. We struggled to find a properly working and maintained email OTP solution for Keycloak and wanted to ensure others wouldn't face the same challenges. By removing all restrictions, we hope to:

- Enable widespread adoption and improvement of the solution
- Allow integration into any project without licensing concerns
- Encourage community contributions and evolution of the code


## Contributing

Contributions are very welcome! Whether it's:

- Bug reports
- Feature requests
- Code contributions
- Documentation improvements
- Translations for new languages

Please feel free to submit issues and pull requests.


## Development Notes

The project uses:

- Maven for building
- [just](https://github.com/casey/just) for common development tasks
- Docker & Docker Compose for testing
- Release Please for versioning and release management
- GitHub Actions for CI/CD

See the `justfile` for available commands and development shortcuts.
