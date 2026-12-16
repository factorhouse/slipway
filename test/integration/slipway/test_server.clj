(ns slipway.test-server
  (:require [slipway :as slipway]
            [slipway.connector.http :as http]
            [slipway.context :as context]
            [slipway.ee10.context :as ee10.context]
            [slipway.ee10.request :as ee10.request]
            [slipway.ee10.servlet :as ee10.servlet]
            [slipway.example.app :as app]
            [slipway.security :as security]
            [slipway.security.oidc :as oidc]
            [slipway.security.oidc.jwks :as oidc.jwks]
            [slipway.security.oidc.jwt :as oidc.jwt]
            [slipway.security.oidc.jwt.at.verification :as oidc.jwt.at.verification]
            [slipway.sente]
            [slipway.server :as server]
            [slipway.session :as session])
  (:import (slipway.security.oauth2 RFC9728ErrorHandler)))

(def state (atom nil))

(defn stop!
  []
  (when-let [server @state]
    (slipway/stop server)))

(defn start!
  "To run a JAAS authenticated server, start a REPL with the following JVM JAAS parameter:
   - Hash User Auth  ->  -Djava.security.auth.login.config=/dev-resources/jaas/hash-jaas.conf
   - LDAP Auth       ->  -Djava.security.auth.login.config=/dev-resources/jaas/ldap-jaas.conf"
  [config]
  (stop!)
  (reset! state (slipway/start config)))

;; ./scripts/keycloak.sh
(defn start-with-openid-auth-code!
  []
  (start! #::server{:connector     {::http/port 3000}
                    :handler       {::context/app-handler      (app/handler)
                                    ::security/handler         :oidc
                                    ::oidc/issuer              "http://localhost:8080/realms/master"
                                    ::oidc/client-id           "slipway"
                                    ::oidc/client-secret       "81a0d6ea-1468-4b20-b115-fa68a8df9cf8"
                                    ::oidc/constraint-mappings app/constraints
                                    ::oidc.jwt/user-id-path    ["name"]

                                    ;; The following three parameters are derived automatically from the issuer
                                    ;; E.g. http://localhost:8080/realms/master/.well-known/openid-configuration
                                    ;; Jetty looks them all up when only ::oidc/issuer is provided
                                    ;; Optional specific endpoint testing
                                    ;::oidc/authorization-endpoint "http://localhost:8080/realms/master/protocol/openid-connect/auth"
                                    ;::oidc/token-endpoint         "http://localhost:8080/realms/master/protocol/openid-connect/token"
                                    ;::oidc/end-session-endpoint   "http://localhost:8080/realms/master/protocol/openid-connect/logout"

                                    ;; Optional redirect testing
                                    ::oidc.jwt/user-roles-path ["realm_access" "roles"]

                                    ::oidc/redirect-success    "/oauth2/openid/callback" ;; defaults to /j_security_check but is configurable
                                    ::oidc/redirect-error      "/login-error" ;; `http://localhost:3000/login-error?error_description_jetty=ID+Token+has+expired` when token expired mid-auth-flow
                                    ::oidc/redirect-logout     "/logout-success"} ;; redirected to post-logout
                    :error-handler app/server-error-handler}))

;; With keycloak.sh and:
;; > ngrok http 3000 --url https://xyz.ngrok-free.dev
(defn start-with-openid-auth-code-proxied!
  []
  (start! #::server{:connector     {::http/port            3000
                                    ::http/http-forwarded? true} ;; <---- specific http-forwarded configuration for proxied oidc
                    :handler       {::context/app-handler      (app/handler)
                                    ::session/same-site        :lax
                                    ::security/handler         :oidc
                                    ::oidc/issuer              "http://localhost:8080/realms/master"
                                    ::oidc/client-id           "slipway"
                                    ::oidc/client-secret       "81a0d6ea-1468-4b20-b115-fa68a8df9cf8"
                                    ::oidc/constraint-mappings app/constraints
                                    ::oidc.jwt/user-id-path    ["name"]
                                    ::oidc.jwt/user-roles-path ["realm_access" "roles"]
                                    ::oidc/redirect-success    "/oauth2/openid/callback" ;; defaults to /j_security_check but is configurable
                                    ::oidc/redirect-error      "/login-error" ;; `http://localhost:3000/login-error?error_description_jetty=ID+Token+has+expired` when token expired mid-auth-flow
                                    ::oidc/redirect-logout     "/logout-success"} ;; redirected to post-logout
                    :error-handler app/server-error-handler}))

;; With keycloak.sh and:
;; Update keycloak-ream-with-clients.json
;;  - "redirectUris": ["http://localhost:3000/*", "https://xyz.ngrok-free.dev/*"],
;; Then
;; > ngrok http 3000 --url https://xyz.ngrok-free.dev
(defn start-with-openid-auth-code-absolute!
  []
  (start! #::server{:connector     {::http/port 3000}
                    :handler       {::context/app-handler        (app/handler)
                                    ::session/same-site          :lax
                                    ::security/handler           :oidc
                                    ::oidc/issuer                "http://localhost:8080/realms/master"
                                    ::oidc/client-id             "slipway"
                                    ::oidc/client-secret         "81a0d6ea-1468-4b20-b115-fa68a8df9cf8"
                                    ::oidc/constraint-mappings   app/constraints
                                    ::oidc.jwt/user-id-path      ["name"]
                                    ::oidc.jwt/user-roles-path   ["realm_access" "roles"] ;; defaults to /j_security_check but is configurable
                                    ::oidc/redirect-absolute-uri "https://xyz.ngrok-free.dev" ;; <---- specific absolute base URI for oidc redirects
                                    ::oidc/redirect-success      "/oauth2/openid/callback" ;; defaults to /j_security_check but is configurable
                                    ::oidc/redirect-error        "/login-error" ;; `http://localhost:3000/login-error?error_description_jetty=ID+Token+has+expired` when token expired mid-auth-flow
                                    ::oidc/redirect-logout       "/logout-success"} ;; redirected to post-logout
                    :error-handler app/server-error-handler}))

;; ./scripts/keycloak.sh
;; ./scripts/keycloak-get-token.sh
;; ./scripts/keycloak-use-token.sh
(defn start-with-openid-client-creds!
  []
  (start! #::server{:connector     {::http/port 3000}
                    :handler       {::context/app-handler                        (app/handler)
                                    ::context/error-handler                      (RFC9728ErrorHandler. true)
                                    ::security/handler                           :oidc
                                    ::session/enabled?                           false
                                    ::oidc/authorization-flow                    :client-credentials
                                    ::oidc/constraint-mappings                   app/constraints
                                    ::oidc.jwks/uri                              "http://localhost:8080/realms/master/protocol/openid-connect/certs"
                                    ::oidc.jwt.at.verification/required-issuer   "http://localhost:8080/realms/master" ;; <-- set in keycloak-realms-with-client.json
                                    ::oidc.jwt.at.verification/required-audience "https://slipway.io/api"
                                    ::oidc.jwt/user-id-path                      ["preferred_username"]
                                    ::oidc.jwt/user-roles-path                   ["realm_access" "roles"]}
                    :error-handler app/server-error-handler}))

(defn ee10-start-with-openid-auth-code!
  []
  (let [app-servlet {::ee10.servlet/path-spec "/"
                     ::ee10.servlet/servlet   (ee10.servlet/handler (app/handler ee10.request/logout-user))}]
    (start! #::server{:connector     {::http/port 3000}
                      :handler       {::server/handler-type      ::ee10.context/handler
                                      ::ee10.context/servlets    [app-servlet]
                                      ::security/handler         :oidc
                                      ::oidc/issuer              "http://localhost:8080/realms/master"
                                      ::oidc/client-id           "slipway"
                                      ::oidc/client-secret       "81a0d6ea-1468-4b20-b115-fa68a8df9cf8"
                                      ::oidc/constraint-mappings app/constraints
                                      ::oidc.jwt/user-id-path    ["name"]

                                      ;; The following three parameters are derived automatically from the issuer
                                      ;; E.g. http://localhost:8080/realms/master/.well-known/openid-configuration
                                      ;; Jetty looks them all up when only ::oidc/issuer is provided
                                      ;; Optional specific endpoint testing
                                      ;::oidc/authorization-endpoint "http://localhost:8080/realms/master/protocol/openid-connect/auth"
                                      ;::oidc/token-endpoint         "http://localhost:8080/realms/master/protocol/openid-connect/token"
                                      ;::oidc/end-session-endpoint   "http://localhost:8080/realms/master/protocol/openid-connect/logout"

                                      ;; Optional redirect testing
                                      ::oidc.jwt/user-roles-path ["realm_access" "roles"]

                                      ::oidc/redirect-success    "/oauth2/openid/callback" ;; defaults to /j_security_check but is configurable
                                      ::oidc/redirect-error      "/login-error" ;; `http://localhost:3000/login-error?error_description_jetty=ID+Token+has+expired` when token expired mid-auth-flow
                                      ::oidc/redirect-logout     "/logout-success"} ;; redirected to post-logout
                      :error-handler app/server-error-handler})))