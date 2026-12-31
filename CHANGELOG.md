# Changelog

## [1.9.4](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.9.3...v1.9.4) (2026-12-31)


### Bug Fixes

* **authenticator:** bind the emailed code to the address it was sent to ([bf2034a](https://github.com/for-keycloak/email-otp-authenticator/commit/bf2034a3cb53a5ee28b25d8dd1ad413f040ec69e))

## [1.9.3](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.9.2...v1.9.3) (2026-12-31)


### Dependencies

* bump postgres from 18.7 to 19.0 ([ea239c8](https://github.com/for-keycloak/email-otp-authenticator/commit/ea239c83536cf756cafa47634e64ffb679073073))

## [1.9.2](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.9.1...v1.9.2) (2026-12-23)


### Dependencies

* bump postgres from 18.6 to 18.7 in the minor-versions group ([c4a4652](https://github.com/for-keycloak/email-otp-authenticator/commit/c4a4652b088f9784a55e8fff45c8fa458cf7c02c))
* bump the minor-versions group across 1 directory with 2 updates ([1566a45](https://github.com/for-keycloak/email-otp-authenticator/commit/1566a456ecaf679aa5217b775c60422946262034))

## [1.9.1](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.9.0...v1.9.1) (2026-12-22)


### Dependencies

* **keycloak:** bump 26.8.3 -&gt; 26.8.4 ([fd51d57](https://github.com/for-keycloak/email-otp-authenticator/commit/fd51d57c8103c71662d717182a0c791f62cdfe1f))


### Continuous Integration

* **keycloak:** check version references are in sync, add recipes to bump, add and remove versions ([78a989f](https://github.com/for-keycloak/email-otp-authenticator/commit/78a989fea96def54897a5d67eb06f28cb52eb1a4))

## [1.9.0](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.8.1...v1.9.0) (2026-12-20)


### Features

* **trust:** allow device trust duration in hours ([3728ca9](https://github.com/for-keycloak/email-otp-authenticator/commit/3728ca9788641eea7496a16510689e6618bb9960))


### Dependencies

* bump the minor-versions group across 1 directory with 2 updates ([fd11725](https://github.com/for-keycloak/email-otp-authenticator/commit/fd1172529d2b27a6b6d4f4db0dcd259fbe13e7b9))
* bump the minor-versions group with 9 updates ([e6e1d06](https://github.com/for-keycloak/email-otp-authenticator/commit/e6e1d068bef04765b4c59632e79dcb0b9eadb481))
* **keycloak:** bump 26.8.1 -&gt; 26.8.3 ([07b79a9](https://github.com/for-keycloak/email-otp-authenticator/commit/07b79a948a8e42179099f4f49f718643eddee3f9))


### Continuous Integration

* **maven:** cache dependencies per Keycloak version and use Google's Maven Central mirror ([38a3a0e](https://github.com/for-keycloak/email-otp-authenticator/commit/38a3a0e3250804404c65a30c6e6b3067592d9bfe))

## [1.8.1](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.8.0...v1.8.1) (2026-10-14)


### Bug Fixes

* **trust:** use a device trust cookie per user and realm ([bd3f477](https://github.com/for-keycloak/email-otp-authenticator/commit/bd3f477fd6bd6e570e49cda289712d94ace42eba))


### Dependencies

* bump actions/upload-artifact ([3448ab2](https://github.com/for-keycloak/email-otp-authenticator/commit/3448ab2e693faa676357044cdadfee1bac740fb6))
* **keycloak:** bump 26.8.0 -&gt; 26.8.1 ([a874a73](https://github.com/for-keycloak/email-otp-authenticator/commit/a874a73467cabead303c8b0aa12ad4185c4485be))

## [1.8.0](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.7.0...v1.8.0) (2026-10-12)


### Features

* **keycloak:** drop 26.2.5 and 26.7.3, default to 26.8.0 ([4f82239](https://github.com/for-keycloak/email-otp-authenticator/commit/4f82239ab508c76fb659ef5bd35ae26d23526daf))


### Bug Fixes

* **authenticator:** report the otp credential type on a correct email code ([bff7639](https://github.com/for-keycloak/email-otp-authenticator/commit/bff76391873a22da3c0dab9a18a4f24670c0e868))

## [1.7.0](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.6.0...v1.7.0) (2026-10-02)


### Features

* **keycloak:** add 26.8.0 and 26.7.5, bump 26.6.2 -&gt; 26.6.4 ([36f0582](https://github.com/for-keycloak/email-otp-authenticator/commit/36f0582fd7ed04a3acfdcf2f27c9cd540c6281c5))


### Dependencies

* bump maven plugins, junit, mockito, postgres, checkout and setup-java ([9ad3346](https://github.com/for-keycloak/email-otp-authenticator/commit/9ad3346522bcf6767a5674d636e0ed7b0e60ebc8))


### Continuous Integration

* **release:** build the JARs on published releases, kidager-bot runs release-please ([f92ff0b](https://github.com/for-keycloak/email-otp-authenticator/commit/f92ff0b8b57bcdfde92e0b52d2a71c69c84152f3))

## [1.6.0](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.5.0...v1.6.0) (2026-10-02)


### Features

* add resend cooldown and per-user limit on emailed codes ([#118](https://github.com/for-keycloak/email-otp-authenticator/issues/118)) ([cbeea45](https://github.com/for-keycloak/email-otp-authenticator/commit/cbeea45b824b9f80d7232c24f0ff435f984615dc))


### Bug Fixes

* **config:** cap issuance settings at their maximum and warn once per config ([#124](https://github.com/for-keycloak/email-otp-authenticator/issues/124)) ([23997e8](https://github.com/for-keycloak/email-otp-authenticator/commit/23997e86285287c11467cf92ae283a67adf1aa0f))
* **i18n:** escape apostrophes in ca, fr and it messages ([#121](https://github.com/for-keycloak/email-otp-authenticator/issues/121)) ([5969892](https://github.com/for-keycloak/email-otp-authenticator/commit/59698922f5e26e91695d0214c9eeae412c6cc643))


### Continuous Integration

* **tests:** run unit tests in the unit job ([#123](https://github.com/for-keycloak/email-otp-authenticator/issues/123)) ([9b86992](https://github.com/for-keycloak/email-otp-authenticator/commit/9b86992d097c1ac409ef738ed78b20062dbcafce))

## [1.5.0](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.4.3...v1.5.0) (2026-09-03)


### Features

* **keycloak:** add 26.7.2 (default); bump default from 26.6.2 ([db8b7a6](https://github.com/for-keycloak/email-otp-authenticator/commit/db8b7a6c13334842198059c63e8347250d01b899)), closes [#103](https://github.com/for-keycloak/email-otp-authenticator/issues/103)


### Bug Fixes

* **conditional:** only guard against null user when the authenticator requires one ([cc86317](https://github.com/for-keycloak/email-otp-authenticator/commit/cc86317e164b5d0f6a173be112b0baa17ea5af4e)), closes [#102](https://github.com/for-keycloak/email-otp-authenticator/issues/102)


### Miscellaneous Chores

* **keycloak:** bump 26.7.2 -&gt; 26.7.3 (20 CVE fixes released 2026-08-31) ([ec7b5ea](https://github.com/for-keycloak/email-otp-authenticator/commit/ec7b5ead3e2e3f202d9f348d06c9a7bad6339492))

## [1.4.3](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.4.2...v1.4.3) (2026-07-21)


### Bug Fixes

* report the otp reference category to engage brute-force protection ([1eae2ec](https://github.com/for-keycloak/email-otp-authenticator/commit/1eae2ecf2c4550fd71a139582be9737e6b2f23bc)), closes [#85](https://github.com/for-keycloak/email-otp-authenticator/issues/85)


### Dependencies

* bump actions/setup-java ([2940553](https://github.com/for-keycloak/email-otp-authenticator/commit/294055368f4b5cb5826323f75baf8286a75895f1))


### Tests

* **brute-force:** assert reference category against allow-list only on Keycloak 26.6+ ([cc16802](https://github.com/for-keycloak/email-otp-authenticator/commit/cc1680286d5b7041d1b87bf1fc4b550f599f5b1a))
* cover brute-force failure counting and lockout for failed OTP attempts ([1deff15](https://github.com/for-keycloak/email-otp-authenticator/commit/1deff152de5d434f13ab4ce03ecc165a0f0ef4f8))

## [1.4.2](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.4.1...v1.4.2) (2026-05-26)


### Dependencies

* bump org.apache.maven.plugins:maven-site-plugin ([6c839b9](https://github.com/for-keycloak/email-otp-authenticator/commit/6c839b93bda5e3dc989cdb97b010fb3d807e7377))

## [1.4.1](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.4.0...v1.4.1) (2026-05-22)


### Dependencies

* bump googleapis/release-please-action from 4.4.0 to 5.0.0 ([b122e01](https://github.com/for-keycloak/email-otp-authenticator/commit/b122e01d2f3a30513ec191eca17be98b207c3bc4))
* bump sigstore/cosign-installer in the minor-versions group ([a931839](https://github.com/for-keycloak/email-otp-authenticator/commit/a9318396574ffab45be2575330db3d9f9c386a06))

## [1.4.0](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.3.5...v1.4.0) (2026-05-21)


### Features

* expose realm in the FreeMarker model for OTP email templates ([4077709](https://github.com/for-keycloak/email-otp-authenticator/commit/40777092864956731c436460172ac8e17ed50511))
* **form:** expose email and maskedEmail attributes on the OTP form ([b0fc538](https://github.com/for-keycloak/email-otp-authenticator/commit/b0fc538c413af83ffb8cde06884066a451d78c51))


### Miscellaneous Chores

* **keycloak:** add 26.6.2 (default), 26.5.7; bump default from 26.5.4 ([ef67325](https://github.com/for-keycloak/email-otp-authenticator/commit/ef67325d43008108c6137015e2fa0e2bace09b39))


### Dependencies

* bump the minor-versions group across 1 directory with 2 updates ([5e8f006](https://github.com/for-keycloak/email-otp-authenticator/commit/5e8f006e04a2e70ef95d6e0e363ba0e12bd57fc8))
* bump the minor-versions group across 1 directory with 5 updates ([35e8918](https://github.com/for-keycloak/email-otp-authenticator/commit/35e89182be4e6294b71b43a3e58fa3adfa40c67d))

## [1.3.5](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.3.4...v1.3.5) (2026-03-03)


### Dependencies

* bump actions/upload-artifact from 6.0.0 to 7.0.0 ([4084174](https://github.com/for-keycloak/email-otp-authenticator/commit/40841745f89cd67dffff2f58d268774199bf5c82))
* bump postgres from 18.2 to 18.3 in the minor-versions group ([b4f96f1](https://github.com/for-keycloak/email-otp-authenticator/commit/b4f96f1e16a8b07a1b8bc0d18866750cda7232a2))
* bump the minor-versions group with 2 updates ([43f6c42](https://github.com/for-keycloak/email-otp-authenticator/commit/43f6c42f5afb387447e5cd89a7746c7344c52e7f))

## [1.3.4](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.3.3...v1.3.4) (2026-02-25)


### Miscellaneous Chores

* **keycloak:** update default version references from 26.5.3 to 26.5.4 ([7d91c22](https://github.com/for-keycloak/email-otp-authenticator/commit/7d91c22d9e672a17387dbafcb0fd52068db48088))


### Dependencies

* bump postgres in the minor-versions group across 1 directory ([b8e76a8](https://github.com/for-keycloak/email-otp-authenticator/commit/b8e76a86cacd8e80f0eba6b34586f33c69b240c5))
* bump the minor-versions group across 1 directory with 2 updates ([04738ea](https://github.com/for-keycloak/email-otp-authenticator/commit/04738ea1a8abd36e4328c9ff4c9af114c7673f3a))

## [1.3.3](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.3.2...v1.3.3) (2026-02-11)


### Miscellaneous Chores

* **keycloak:** update default version references from 26.5.2 to 26.5.3 ([b4ee770](https://github.com/for-keycloak/email-otp-authenticator/commit/b4ee770cf02f2d98b65cb0c22fc86fbbe800c386))


### Dependencies

* bump keycloak/keycloak in the minor-versions group ([3f59a11](https://github.com/for-keycloak/email-otp-authenticator/commit/3f59a11c7f26df50f57350c3a015996097f9de00))
* bump the minor-versions group with 5 updates ([dcaccb0](https://github.com/for-keycloak/email-otp-authenticator/commit/dcaccb0461302dbc535bf60c9aacc0f785d34016))

## [1.3.2](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.3.1...v1.3.2) (2026-02-03)


### Dependencies

* bump org.apache.maven.plugins:maven-compiler-plugin ([873d112](https://github.com/for-keycloak/email-otp-authenticator/commit/873d112d086a7c29cdb054f0d6d7a272bc7465a1))

## [1.3.1](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.3.0...v1.3.1) (2026-01-27)


### Dependencies

* bump org.junit.jupiter:junit-jupiter from 5.11.4 to 6.0.2 ([f2f8872](https://github.com/for-keycloak/email-otp-authenticator/commit/f2f8872dbb9bea6712f364a24034b25218c24161))
* bump postgres from 17.4 to 18.1 ([1882fe5](https://github.com/for-keycloak/email-otp-authenticator/commit/1882fe5cf694f6f5498b8e54701574d8efbace6c))
* bump the minor-versions group with 2 updates ([b4128b6](https://github.com/for-keycloak/email-otp-authenticator/commit/b4128b64b6fd91d9a38e274855b508afa86588e3))

## [1.3.0](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.2.4...v1.3.0) (2026-01-27)


### Features

* **trust:** add IP and device trust to skip repeated OTP ([1f51527](https://github.com/for-keycloak/email-otp-authenticator/commit/1f51527491abb062b451c7e7c625e47ea1e34511))


### Bug Fixes

* **e2e:** accept both numerals formats across Keycloak versions ([94b0f31](https://github.com/for-keycloak/email-otp-authenticator/commit/94b0f31e744b4f9e7cb8ff606597a15da35aa712))


### Tests

* **trust:** add unit and e2e tests for trust features ([7f6583b](https://github.com/for-keycloak/email-otp-authenticator/commit/7f6583b818ec7c923d1cb0aa8bc08b63110e5f87))


### Continuous Integration

* **tests:** add parallel workflow for unit and e2e tests ([79e1279](https://github.com/for-keycloak/email-otp-authenticator/commit/79e1279181280038374b30a5408e5e4cd62c33db))

## [1.2.4](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.2.3...v1.2.4) (2026-01-25)


### Continuous Integration

* **workflows:** harden permissions and use GITHUB_TOKEN ([df007f5](https://github.com/for-keycloak/email-otp-authenticator/commit/df007f57c45d6443a96dbb37bc1e012a2c00ed11))

## [1.2.3](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.2.2...v1.2.3) (2026-01-25)


### Dependencies

* bump the minor-versions group across 1 directory with 6 updates ([#30](https://github.com/for-keycloak/email-otp-authenticator/issues/30)) ([eda1bb0](https://github.com/for-keycloak/email-otp-authenticator/commit/eda1bb0188b2acda1e8ab0df6af4318d13e55e6f))

## [1.2.2](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.2.1...v1.2.2) (2026-01-25)


### Bug Fixes

* **auth:** prevent 2FA bypass when user lacks required role in alternative flows ([954adb7](https://github.com/for-keycloak/email-otp-authenticator/commit/954adb7c9caee2d9466ecb507294b0cad919fd19))


### Miscellaneous Chores

* **build:** update Keycloak versions ([933cd80](https://github.com/for-keycloak/email-otp-authenticator/commit/933cd803ffb8c4d751a5bf948f0400d859486099))


### Dependencies

* **ci:** bump actions/checkout to v6.0.2 ([2d57874](https://github.com/for-keycloak/email-otp-authenticator/commit/2d578747cdff0dccca0dd0ff916b92da499b9338))

## [1.2.1](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.2.0...v1.2.1) (2026-01-25)


### Bug Fixes

* **ci:** update cosign command for v4 bundle format ([c1d67ee](https://github.com/for-keycloak/email-otp-authenticator/commit/c1d67eee8b87657acc8856da52b7dc3b9b6da2c1))

## [1.2.0](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.1.4...v1.2.0) (2026-01-25)


### Features

* **build:** add support for Keycloak 26.2.5-26.5.1 ([689b796](https://github.com/for-keycloak/email-otp-authenticator/commit/689b7961d4cd449affa5457787f459b32dbfdc41))
* **otp:** add role-based conditional authentication ([70c201e](https://github.com/for-keycloak/email-otp-authenticator/commit/70c201ea640ef17a1a20feb5fc0c8e584ce49439)), closes [#15](https://github.com/for-keycloak/email-otp-authenticator/issues/15)


### Bug Fixes

* **email:** calculate TTL minutes in Java instead of FreeMarker ([e5b6572](https://github.com/for-keycloak/email-otp-authenticator/commit/e5b65729b36e30c22473521678f870b0c0c8ea84))


### Tests

* **e2e:** add Playwright end-to-end tests ([5e16d7b](https://github.com/for-keycloak/email-otp-authenticator/commit/5e16d7bd12f2f6abe684ebf926f2ee55cb5eaa25))


### Continuous Integration

* **release:** update GitHub Actions to latest versions ([2ad13a5](https://github.com/for-keycloak/email-otp-authenticator/commit/2ad13a5b2ffad8da68f4100822b84b7b8afd9cf1))

## [1.1.4](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.1.3...v1.1.4) (2025-05-05)


### Bug Fixes

* regenerate a new code when clicking on resend ([#13](https://github.com/for-keycloak/email-otp-authenticator/issues/13)) ([2934627](https://github.com/for-keycloak/email-otp-authenticator/commit/293462754bdb1b923abb60d1c723f07c619a0027))

## [1.1.3](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.1.2...v1.1.3) (2025-05-02)


### Bug Fixes

* only regenerate otp when needed ([#11](https://github.com/for-keycloak/email-otp-authenticator/issues/11)) ([32bd510](https://github.com/for-keycloak/email-otp-authenticator/commit/32bd5109a01a41d179e5173a8d099e3f9d0d72de))

## [1.1.2](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.1.1...v1.1.2) (2025-04-23)


### Dependencies

* bump jakarta.ws.rs:jakarta.ws.rs-api from 3.1.0 to 4.0.0 ([#3](https://github.com/for-keycloak/email-otp-authenticator/issues/3)) ([d09c727](https://github.com/for-keycloak/email-otp-authenticator/commit/d09c72784d4d93cb51b918ca9d837bd89f5a2bc9))
* bump maven from 3.9.9-eclipse-temurin-21-jammy to 3-eclipse-temurin-22-jammy in /infra in the minor-versions group ([#2](https://github.com/for-keycloak/email-otp-authenticator/issues/2)) ([7a6541a](https://github.com/for-keycloak/email-otp-authenticator/commit/7a6541abf0e4ee670166faeea6a0422165f94e77))
* bump sigstore/cosign-installer from 3.8.1 to 3.8.2 in the minor-versions group ([#8](https://github.com/for-keycloak/email-otp-authenticator/issues/8)) ([08319f4](https://github.com/for-keycloak/email-otp-authenticator/commit/08319f411ad88db1c613beb6c792e8f6eacc173a))

## [1.1.1](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.1.0...v1.1.1) (2025-04-18)


### Documentation

* added some missing docs and auto update version in README.md ([ad850e8](https://github.com/for-keycloak/email-otp-authenticator/commit/ad850e8b14522153f42aecf4c8272ccd3a3ccab2))


### Miscellaneous Chores

* add a pull request template ([af7b4d4](https://github.com/for-keycloak/email-otp-authenticator/commit/af7b4d4dbc452ae9575dbf050bcff2c6051337b1))
* add UNLICENSE file ([f75339b](https://github.com/for-keycloak/email-otp-authenticator/commit/f75339bf18b795f6d2c1d35ef590a5dd691fbf0c))

## [1.1.0](https://github.com/for-keycloak/email-otp-authenticator/compare/v1.0.0...v1.1.0) (2025-04-18)


### Features

* add conditional filters on role ([27ff32f](https://github.com/for-keycloak/email-otp-authenticator/commit/27ff32f795c92f7b01be32a2f075499bfa2e863b))


### Bug Fixes

* error messages ([e7c6cf5](https://github.com/for-keycloak/email-otp-authenticator/commit/e7c6cf5b132b9247faac4c7a87b115b934b068b5))


### Documentation

* fix typo in installation instructions ([a4d33c4](https://github.com/for-keycloak/email-otp-authenticator/commit/a4d33c4a3be0a7f9a1073cbe5de537aa733a9842))


### Miscellaneous Chores

* update login template ([e1da760](https://github.com/for-keycloak/email-otp-authenticator/commit/e1da760f98be89b4a4e33b6677c5821385dffab7))
* update translations ([86e3868](https://github.com/for-keycloak/email-otp-authenticator/commit/86e38685ca32dba69b382cacb87a815b40ecaa90))

## 1.0.0 (2025-04-16)


### Features

* **Email OTP Authenticator:** first release ([95b68fa](https://github.com/for-keycloak/email-otp-authenticator/commit/95b68fa05209e3cf48463043fb39d5e57f62157e))
