# Change Log
All notable changes to this project will be documented in this file. This change log follows the conventions of [keepachangelog.com](http://keepachangelog.com/)
add okta at verification implementation

## [2.1.18] - 2026-12-07

* Bump to Jetty 12.1.16

## [2.1.17] - 2026-11-12

* Bump to Jetty 12.1.15
* 
## [2.1.16] - 2026-10-06

* Bump to Jetty 12.1.14 and Nimbus Jose 10.10

## [2.1.15] - 2026-09-22

* Support absolute base URI configuration for OIDC authorization code flow

## [2.1.14] - 2026-09-21

* Add missing Okta require in access token ns

## [2.1.13] - 2026-09-21

* Tests and bugfix for Okta vendor-specific access token validation

## [2.1.12] - 2026-09-18

* Provide support for Okta vendor-specific access token validation

## [2.1.11] - 2026-09-16

* Improve http-uri state and provide `request/url` convenience function

## [2.1.10] - 2026-09-16

* Introduce RFC9728 and plain JSON error handler implementations

## [2.1.9] - 2026-09-15

* Improved debug-logging and parameter naming

## [2.1.8] - 2026-09-15

* Introduce HasURIContext protocol for request, request-map types with `(uri-context ..)`

## [2.1.7] - 2026-09-14

* Provide utility functions to support implementation of [RFC 9728: OAuth 2.0 Protected Resource Metadata](https://www.rfc-editor.org/info/rfc9728/).

## [2.1.6] - 2026-09-10

* Provide `:slipway.request` utility functions for uri-context, request, and response access.

## [2.1.5] - 2026-09-09

* Provide `:slipway.security.oidc.jwt.at.verification.cognito` vendor-specific access-token verification

## [2.1.4] - 2026-09-07

* Rename `:slipway.security.oidc.jwt.at.verification` configuration

## [2.1.3] - 2026-09-07

* Rename `:slipway.security.oidc.jwks/endpoint` > `:slipway.security.oidc.jwks/uri`

## [2.1.2] - 2026-09-07

* Update Jetty, Clojure, and Logback dependencies to latest.

## [2.1.1] - 2026-08-31

* Update to suitable README.md for current implementation
* Provide `oidc/check-credentials` function for token refresh and session invalidation

## [2.1.0] - 2026-08-26

* Update README.md

## [2.0.17] - 2026-08-19

* Adjust jwt configuration to take oidc standard token names instead of keywords

## [2.0.16] - 2026-08-18

* Refactor from `openid` to `oidc`

## [2.0.15] - 2026-08-18

* Provide optional post-authentication, pre-identity creation user-fn

## [2.0.14] - 2026-08-18

* Provide oidc/token-field accessor functions

## [2.0.13] - 2026-08-17

* Provide oidc/principal helper function

## [2.0.12] - 2026-08-17

* Provide standalone invalidate-session function in request ns

## [2.0.11] - 2026-08-17

* Make redeem-refresh-token return a future

## [2.0.10] - 2026-08-17

* Add user-expires-in function to request ns

## [2.0.9] - 2026-08-17

* User expires-in function

## [2.0.8] - 2026-08-10

* User in-role function
* Fix user logout debug output

## [2.0.7] - 2026-08-06

A signficant release that introduces:

* OIDC Authentication
  * Authorization Code flow for web-ui
  * Client Credentials flow for api
  * Refresh token redemption
* Mixed context-handlers via context-handler-collection
* Virtual hosts, pinning context-handlers to specific connectors (and/or domains, etc)
* Reworking of almost all configuration

This will be documented and re-released as 2.1.0 shortly.

## [2.0.6] - 2026-06-03

* Reduce websocket error logs to simply type/message rather than full stacktrace

## [2.0.5] - 2026-06-02

* Log Jetty websocket errors at ERROR level (up from DEBUG)
* Update to Jetty 12.1.10 and bump minor dependencies 

## [2.0.4] - 2026-06-02

Revert sente to v1.17.0

## [2.0.3] - 2026-05-13

Support configuring all HttpCompliance modes.

## [2.0.2] - 2026-05-11

Support configuring HttpCompliance/RFC2616

## [2.0.1] - 2026-04-27

**Breaking**: Update to Jetty 12.1, archive all previous versions.

* Update to Jetty 12.1, update CI to JDK 17.
* Update Sente to 1.21.0.
* Archive all older versions, no more support for Jetty 9, 10, 11.
* Some breaking changes to configuration parameters.
* Breaking changes to compression configuration (former Gzip implementation deprecated).

## [1.1.21] - 2025-08-26

Update to latest Jetty 9 - 9.4.58.v20250814, 10 - 10.0.26, 11 - 11.0.26 versions.

## [1.1.20] - 2025-03-24

Update to latest Jetty 9 - 9.4.57.v20241219, 10 - 10.0.25, 11 - 11.0.25 versions.

## [1.1.19] - 2025-02-10

Resolve CVE-2024-52046. Jetty bumped to latest minor with node JAAS code adjusts, so we can do the same.

https://www.cve.org/CVERecord?id=CVE-2024-52046

## [1.1.18] - 2024-12-09

Introduce ability configure HSTS (HTTP Strict Transport Security) with new slipway.connector.https settings:

* :sts-max-age
* :sts-include-subdomains?

For more information, see: https://github.com/factorhouse/kpow/issues/35

Also made these http/https settings configurable (default false, previously hard-coded to false):

* :send-server-version?
* :send-date-header?

## [1.1.17] - 2024-09-05

Bump to latest Jetty version (11.0.24 or equivalent)

## [1.1.16] - 2024-09-02

Bump to latest Jetty version (11.0.23 or equivalent)

## [1.1.15] - 2024-07-24

Bump to latest Jetty version (11.0.22 or equivalent)

## [1.1.14] - 2024-06-04

Bump to latest Jetty version (11.0.21 or equivalent)

## [1.1.13] - 2024-02-23

Bump to latest Jetty9 sponsored support version (9.4.54.v20240208) other Jetty versions remain the same at 11.0.20 or equivalent.

## [1.1.12] - 2024-02-05

Bump to latest Jetty version (11.0.20 or equivalent)

## [1.1.11] - 2024-01-08

Bump to latest Jetty version (11.0.19 or equivalent)

## [1.1.10] - 2023-11-01

Bump to latest Jetty version (11.0.18 or equivalent)

## [1.1.9] - 2023-10-16

Bump to latest Jetty version (11.0.17 or equivalent)

## [1.1.8] - 2023-09-05

- Bump to latest Jetty version (11.0.16 or equivalent)

## [1.1.7] - 2023-04-27

- Bump to latest Jetty version (11.0.15 or equivalent)

## [1.1.6] - 2023-03-02

- Bump to latest Jetty version (11.0.14 or equivalent)

## [1.1.5] - 2022-12-16

- Bump to latest Jetty version (11.0.13 or equivalent)
- Update readme.md

## [1.1.4] - 2022-12-06

- Rename slipway.auth to slipway.security
- Improve startup logging
- Permit configurable IdentityService
- Minor reflection fix

## [1.1.3] - 2022-12-02

- Improve websocket config logging on startup
- Rename authz namespace to auth

## [1.1.2] - 2022-11-30
### Changed
- Remove explicit defaulting of Gzip content types
- Minor auth comment and realm configuration change
- Bump Jetty9 deps to latest

## [1.1.1] - 2022-11-21
### Changed
- Alignment of default configuration with previous versions

## [1.1.0] - 2022-09-27
### Changed
- Project structure reconfiguration and refactoring pre-public availability

## [1.0.7] - 2022-07-14
### Changed
- Bump Jetty versions to resolve CVE-2022-2047
 
## [1.0.6] - 2022-06-09
### Fixed
- Set ContextPath to `/` instead of `/*` to stop unnecessary logging of `o.e.j.s.ServletContextHandler@3ed292ae{/,null,STOPPED} contextPath ends with /*`

## [1.0.5] - 2022-04-08
### Changed
- SessionHandler: prefer `:session` key over `:cookie`

## [1.0.4] - 2022-04-08
### Changed
- Update exception for misconfigured hash login

## [1.0.3] - 2022-04-08
### Changed
- Add configuration option `:gzip-min-size`
- Add `:cookie` option to configure `org.eclipse.jetty.server.session.SessionHandler` auth handler

## [1.0.2] - 2022-04-07
### Changed
- **Jetty9** - pass in response body in the case of WS upgrade error.

## [1.0.1] - 2022-04-07
### Fixed
- **Jetty9** - better handle edge cases of upgrading WebSockets.

## [1.0.0] - 2022-04-06
### Added
- Initial release.
