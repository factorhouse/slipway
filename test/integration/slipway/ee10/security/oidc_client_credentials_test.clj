(ns slipway.ee10.security.oidc-client-credentials-test
  (:require [clj-http.client :as client]
            [clojure.test :refer [deftest is testing]]
            [slipway.connector.http :as http]
            [slipway.context :as context]
            [slipway.ee10.context :as ee10.context]
            [slipway.ee10.request :as ee10.request]
            [slipway.ee10.servlet :as ee10.servlet]
            [slipway.example.app :as app]
            [slipway.example.html :as html]
            [slipway.principal :as-alias principal]
            [slipway.security :as security]
            [slipway.security.oidc :as oidc]
            [slipway.security.oidc.jwk :as oidc.jwk]
            [slipway.security.oidc.jwk.rsa :as oidc.jwk.rsa]
            [slipway.security.oidc.jwt.at.verification :as oidc.jwt.at.verification]
            [slipway.sente]
            [slipway.server :as server]
            [slipway.session :as session]
            [slipway.test-server :as test-server]
            [slipway.user :as-alias user])
  (:import (com.nimbusds.jose JOSEObjectType JWSAlgorithm JWSHeader$Builder)
           (com.nimbusds.jose.crypto RSASSASigner)
           (com.nimbusds.jose.jwk RSAKey)
           (com.nimbusds.jwt JWTClaimsSet$Builder SignedJWT)
           (java.time Instant)
           (java.util Date List)
           (slipway.handler JSONErrorHandler)
           (slipway.security.oauth2 RFC9728ErrorHandler)))

(defn signed-jwt ^SignedJWT
  [^RSAKey rsa-key {:keys [typ jti iss aud sub iat exp]}]
  (let [header  (-> (JWSHeader$Builder. JWSAlgorithm/RS256)
                    (.type (JOSEObjectType. typ))
                    (.keyID (.getKeyID rsa-key))
                    (.build))
        builder (JWTClaimsSet$Builder.)]
    (when iss (.issuer builder iss))
    (when jti (.jwtID builder jti))
    (when aud
      (if (instance? String aud)
        (.audience builder ^String aud)
        (.audience builder ^List aud)))
    (when sub (.subject builder sub))
    (when iat (.issueTime builder (Date/from (Instant/ofEpochSecond iat))))
    (when exp (.expirationTime builder (Date/from (Instant/ofEpochSecond exp))))
    (doto (SignedJWT. header (.build builder))
      (.sign (RSASSASigner. (.toRSAPrivateKey rsa-key))))))

(deftest client-credentials-flow

  (try

    (let [rsa-key (oidc.jwk.rsa/jwk {})
          now     (.getEpochSecond (Instant/now))]

      (test-server/start!
       #::server{:connector     {::http/port 3000}
                 :handler       {::context/type                               ::ee10.context/handler
                                 ::ee10.context/servlets                      [{::ee10.servlet/path-spec "/"
                                                                                ::ee10.servlet/servlet   (ee10.servlet/handler
                                                                                                          (app/handler ee10.request/logout-user))}]
                                 ::context/error-handler                      (RFC9728ErrorHandler. false)
                                 ::security/handler                           :oidc
                                 ::session/enabled?                           false
                                 ::oidc/authorization-flow                    :client-credentials
                                 ::oidc.jwk/source                            :rsa
                                 ::oidc.jwk.rsa/key                           rsa-key
                                 ::oidc.jwt.at.verification/required-issuer   "http://localhost:8080/realms/master"
                                 ::oidc.jwt.at.verification/required-audience "https://slipway.io/api" ;; <-- set in keycloak-realms-with-client.json
                                 ::oidc/constraint-mappings                   app/constraints}
                 :error-handler app/server-error-handler})

      (testing "no authorization header"

        (is (= {:reason-phrase         "Unauthorized"
                :status                401
                :headers               {"Cache-Control"    "must-revalidate,no-cache,no-store"
                                        "Connection"       "close"
                                        "Content-Length"   "80"
                                        "Content-Type"     "application/json"
                                        "Vary"             "Accept-Encoding"
                                        ;; RFC9728ErrorHandler includes this specific WWW-Authenticate header
                                        "WWW-Authenticate" "Bearer resource_metadata=\"http://localhost:3000/.well-known/oauth-protected-resource\""}
                :body                  "{\n\"message\":\"Unauthorized\",\n\"url\":\"http://localhost:3000/user\",\n\"status\":\"401\"\n}"
                :length                80
                :cached                nil

                :chunked?              false
                :orig-content-encoding nil
                :protocol-version      {:major 1
                                        :minor 1
                                        :name  "HTTP"}
                :repeatable?           false
                :streaming?            true
                :trace-redirects       []}
               (dissoc (client/request {:url              "http://localhost:3000/user"
                                        :method           "GET"
                                        :throw-exceptions false}) :http-client :request-time))))

      (testing "malformed authorization header"

        (is (= 401
               (:status (client/request {:url              "http://localhost:3000/user"
                                         :method           "GET"
                                         :headers          {:authorization "Bearer gibberish"}
                                         :throw-exceptions false})))))

      (testing "valid token"

        (let [token (-> (signed-jwt rsa-key
                                    {:typ "at+jwt"
                                     :iss "http://localhost:8080/realms/master"
                                     :jti "trrtcc:f28c3021-a469-59d4-7c94-52e94357086d"
                                     :aud "https://slipway.io/api"
                                     :sub "slipway-user-x"
                                     :iat now
                                     :exp (+ now 120)})
                        (.serialize))]
          (is (= {:protocol-version      {:name "HTTP", :major 1, :minor 1}
                  :status                200
                  :reason-phrase         "OK"
                  :orig-content-encoding "gzip"
                  :headers               {"Connection"   "close"
                                          "Content-Type" "text/html"
                                          "Vary"         "Accept-Encoding"}
                  :body                  (html/user-page {::user/identity
                                                          {::principal/type  ::oidc/principal
                                                           ::principal/name  "slipway-user-x"
                                                           ::user/roles      #{}
                                                           ::user/expires-at (Instant/ofEpochMilli Long/MAX_VALUE)}})}
                 (-> (client/request {:url              "http://localhost:3000/user"
                                      :method           "GET"
                                      :headers          {:authorization (str "Bearer " token)}
                                      :throw-exceptions false})
                     (select-keys [:protocol-version :status :reason-phrase :body :headers :orig-content-encoding]))))))

      (testing "jwt signed by the a different key"

        (let [token (-> (signed-jwt (oidc.jwk.rsa/jwk {})
                                    {:typ "at+jwt"
                                     :iss "http://localhost:8080/realms/master"
                                     :jti "trrtcc:f28c3021-a469-59d4-7c94-52e94357086d"
                                     :aud "https://slipway.io/api"
                                     :sub "slipway-user-x"
                                     :iat now
                                     :exp (+ now 120)})
                        (.serialize))]
          (is (= 401 (:status (client/request {:url              "http://localhost:3000/user"
                                               :method           "GET"
                                               :headers          {:authorization (str "Bearer " token)}
                                               :throw-exceptions false}))))))

      (testing "missing iss"

        (let [token (-> (signed-jwt rsa-key
                                    {:typ "at+jwt"
                                     :jti "trrtcc:f28c3021-a469-59d4-7c94-52e94357086d"
                                     :aud "https://slipway.io/api"
                                     :sub "slipway-user-x"
                                     :iat now
                                     :exp (+ now 120)})
                        (.serialize))]
          (is (= 401 (:status (client/request {:url              "http://localhost:3000/user"
                                               :method           "GET"
                                               :headers          {:authorization (str "Bearer " token)}
                                               :throw-exceptions false}))))))

      (testing "wrong iss"

        (let [token (-> (signed-jwt rsa-key
                                    {:typ "at+jwt"
                                     :iss "http://localhost:8080/realms/wrong-iss"
                                     :jti "trrtcc:f28c3021-a469-59d4-7c94-52e94357086d"
                                     :aud "https://slipway.io/api"
                                     :sub "slipway-user-x"
                                     :iat now
                                     :exp (+ now 120)})
                        (.serialize))]
          (is (= 401 (:status (client/request {:url              "http://localhost:3000/user"
                                               :method           "GET"
                                               :headers          {:authorization (str "Bearer " token)}
                                               :throw-exceptions false}))))))

      (testing "missing aud"

        (let [token (-> (signed-jwt rsa-key
                                    {:typ "at+jwt"
                                     :iss "http://localhost:8080/realms/master"
                                     :jti "trrtcc:f28c3021-a469-59d4-7c94-52e94357086d"
                                     :sub "slipway-user-x"
                                     :iat now
                                     :exp (+ now 120)})
                        (.serialize))]
          (is (= 401 (:status (client/request {:url              "http://localhost:3000/user"
                                               :method           "GET"
                                               :headers          {:authorization (str "Bearer " token)}
                                               :throw-exceptions false}))))))

      (testing "wrong aud"

        (let [token (-> (signed-jwt rsa-key
                                    {:typ "at+jwt"
                                     :iss "http://localhost:8080/realms/master"
                                     :jti "trrtcc:f28c3021-a469-59d4-7c94-52e94357086d"
                                     :aud "https://other-service.io/api"
                                     :sub "slipway-user-x"
                                     :iat now
                                     :exp (+ now 120)})
                        (.serialize))]
          (is (= 401 (:status (client/request {:url              "http://localhost:3000/user"
                                               :method           "GET"
                                               :headers          {:authorization (str "Bearer " token)}
                                               :throw-exceptions false}))))))

      (testing "acceptable token with multiple aud"

        (let [token (-> (signed-jwt rsa-key
                                    {:typ "at+jwt"
                                     :iss "http://localhost:8080/realms/master"
                                     :jti "trrtcc:f28c3021-a469-59d4-7c94-52e94357086d"
                                     :aud ["account" "https://slipway.io/api"]
                                     :sub "slipway-user-x"
                                     :iat now
                                     :exp (+ now 120)})
                        (.serialize))]
          (is (= 200 (:status (client/request {:url              "http://localhost:3000/user"
                                               :method           "GET"
                                               :headers          {:authorization (str "Bearer " token)}
                                               :throw-exceptions false}))))))

      (testing "failed token with multiple aud, none match"

        (let [token (-> (signed-jwt rsa-key
                                    {:typ "at+jwt"
                                     :iss "http://localhost:8080/realms/master"
                                     :jti "trrtcc:f28c3021-a469-59d4-7c94-52e94357086d"
                                     :aud ["account" "https://other-service.io/api"]
                                     :sub "slipway-user-x"
                                     :iat now
                                     :exp (+ now 120)})
                        (.serialize))]
          (is (= 401 (:status (client/request {:url              "http://localhost:3000/user"
                                               :method           "GET"
                                               :headers          {:authorization (str "Bearer " token)}
                                               :throw-exceptions false}))))))

      (testing "missing jti"

        (let [token (-> (signed-jwt rsa-key
                                    {:typ "at+jwt"
                                     :iss "http://localhost:8080/realms/master"
                                     :aud "https://slipway.io/api"
                                     :sub "slipway-user-x"
                                     :iat now
                                     :exp (+ now 120)})
                        (.serialize))]
          (is (= 401 (:status (client/request {:url              "http://localhost:3000/user"
                                               :method           "GET"
                                               :headers          {:authorization (str "Bearer " token)}
                                               :throw-exceptions false}))))))

      (testing "missing sub"

        (let [token (-> (signed-jwt rsa-key
                                    {:typ "at+jwt"
                                     :iss "http://localhost:8080/realms/master"
                                     :jti "trrtcc:f28c3021-a469-59d4-7c94-52e94357086d"
                                     :aud "https://slipway.io/api"
                                     :iat now
                                     :exp (+ now 120)})
                        (.serialize))]
          (is (= 401 (:status (client/request {:url              "http://localhost:3000/user"
                                               :method           "GET"
                                               :headers          {:authorization (str "Bearer " token)}
                                               :throw-exceptions false}))))))
      (testing "missing iat"

        (let [token (-> (signed-jwt rsa-key
                                    {:typ "at+jwt"
                                     :iss "http://localhost:8080/realms/master"
                                     :jti "trrtcc:f28c3021-a469-59d4-7c94-52e94357086d"
                                     :aud "https://slipway.io/api"
                                     :sub "slipway-user-x"
                                     :exp (+ now 120)})
                        (.serialize))]
          (is (= 401 (:status (client/request {:url              "http://localhost:3000/user"
                                               :method           "GET"
                                               :headers          {:authorization (str "Bearer " token)}
                                               :throw-exceptions false}))))))

      (testing "missing exp"

        (let [token (-> (signed-jwt rsa-key
                                    {:typ "at+jwt"
                                     :iss "http://localhost:8080/realms/master"
                                     :jti "trrtcc:f28c3021-a469-59d4-7c94-52e94357086d"
                                     :aud "https://slipway.io/api"
                                     :sub "slipway-user-x"
                                     :iat now})
                        (.serialize))]
          (is (= 401 (:status (client/request {:url              "http://localhost:3000/user"
                                               :method           "GET"
                                               :headers          {:authorization (str "Bearer " token)}
                                               :throw-exceptions false}))))))

      (testing "expired jwt"

        (let [token (-> (signed-jwt rsa-key
                                    {:typ "at+jwt"
                                     :iss "http://localhost:8080/realms/master"
                                     :jti "trrtcc:f28c3021-a469-59d4-7c94-52e94357086d"
                                     :aud "https://slipway.io/api"
                                     :sub "slipway-user-x"
                                     :iat (- now 120)
                                     :exp (- now 100)})
                        (.serialize))]
          (is (= 401 (:status (client/request {:url              "http://localhost:3000/user"
                                               :method           "GET"
                                               :headers          {:authorization (str "Bearer " token)}
                                               :throw-exceptions false})))))))

    (finally
      (test-server/stop!))))

(deftest client-credentials-flow-with-configured-oauth2-resource

  (try

    (let [rsa-key (oidc.jwk.rsa/jwk {})]

      (test-server/start!
       #::server{:connector     {::http/port 3000}
                 :handler       {::context/type                               ::ee10.context/handler
                                 ::ee10.context/servlets                      [{::ee10.servlet/path-spec "/"
                                                                                ::ee10.servlet/servlet   (ee10.servlet/handler
                                                                                                          (app/handler ee10.request/logout-user))}]
                                 ::context/error-handler                      (RFC9728ErrorHandler. "https://myhost:123" false)
                                 ::security/handler                           :oidc
                                 ::session/enabled?                           false
                                 ::oidc/authorization-flow                    :client-credentials
                                 ::oidc.jwk/source                            :rsa
                                 ::oidc.jwk.rsa/key                           rsa-key
                                 ::oidc.jwt.at.verification/required-issuer   "http://localhost:8080/realms/master"
                                 ::oidc.jwt.at.verification/required-audience "https://slipway.io/api" ;; <-- set in keycloak-realms-with-client.json
                                 ::oidc/constraint-mappings                   app/constraints}
                 :error-handler app/server-error-handler})

      (testing "no authorization header"

        (is (= {:reason-phrase         "Unauthorized"
                :status                401
                :headers               {"Cache-Control"    "must-revalidate,no-cache,no-store"
                                        "Connection"       "close"
                                        "Content-Length"   "80"
                                        "Content-Type"     "application/json"
                                        "Vary"             "Accept-Encoding"
                                        ;; RFC9728ErrorHandler includes this specific WWW-Authenticate header
                                        "WWW-Authenticate" "Bearer resource_metadata=\"https://myhost:123/.well-known/oauth-protected-resource\""}
                :body                  "{\n\"message\":\"Unauthorized\",\n\"url\":\"http://localhost:3000/user\",\n\"status\":\"401\"\n}"
                :length                80
                :cached                nil

                :chunked?              false
                :orig-content-encoding nil
                :protocol-version      {:major 1
                                        :minor 1
                                        :name  "HTTP"}
                :repeatable?           false
                :streaming?            true
                :trace-redirects       []}
               (dissoc (client/request {:url              "http://localhost:3000/user"
                                        :method           "GET"
                                        :throw-exceptions false}) :http-client :request-time)))))

    (finally
      (test-server/stop!))))

(deftest client-credentials-flow-with-json-error-handler

  (try

    (let [rsa-key (oidc.jwk.rsa/jwk {})]

      (test-server/start!
       #::server{:connector     {::http/port 3000}
                 :handler       {::context/type                               ::ee10.context/handler
                                 ::ee10.context/servlets                      [{::ee10.servlet/path-spec "/"
                                                                                ::ee10.servlet/servlet   (ee10.servlet/handler
                                                                                                          (app/handler ee10.request/logout-user))}]
                                 ::context/error-handler                      (JSONErrorHandler. false)
                                 ::security/handler                           :oidc
                                 ::session/enabled?                           false
                                 ::oidc/authorization-flow                    :client-credentials
                                 ::oidc.jwk/source                            :rsa
                                 ::oidc.jwk.rsa/key                           rsa-key
                                 ::oidc.jwt.at.verification/required-issuer   "http://localhost:8080/realms/master"
                                 ::oidc.jwt.at.verification/required-audience "https://slipway.io/api" ;; <-- set in keycloak-realms-with-client.json
                                 ::oidc/constraint-mappings                   app/constraints}
                 :error-handler app/server-error-handler})

      (testing "no authorization header"

        (is (= {:reason-phrase         "Unauthorized"
                :status                401
                :headers               {"Cache-Control"  "must-revalidate,no-cache,no-store"
                                        "Connection"     "close"
                                        "Content-Length" "80"
                                        "Content-Type"   "application/json"
                                        "Vary"           "Accept-Encoding"}
                :body                  "{\n\"message\":\"Unauthorized\",\n\"url\":\"http://localhost:3000/user\",\n\"status\":\"401\"\n}"
                :length                80
                :cached                nil

                :chunked?              false
                :orig-content-encoding nil
                :protocol-version      {:major 1
                                        :minor 1
                                        :name  "HTTP"}
                :repeatable?           false
                :streaming?            true
                :trace-redirects       []}
               (dissoc (client/request {:url              "http://localhost:3000/user"
                                        :method           "GET"
                                        :throw-exceptions false}) :http-client :request-time)))))

    (finally
      (test-server/stop!))))
