(ns slipway.ee10.server.forwarded-test
  (:require [clojure.test :refer [deftest is testing]]
            [slipway.compression :as compression]
            [slipway.connector.http :as http]
            [slipway.connector.https :as https]
            [slipway.context :as context]
            [slipway.ee10.context :as ee10.context]
            [slipway.ee10.request :as ee10.request]
            [slipway.ee10.servlet :as ee10.servlet]
            [slipway.example.app :as app]
            [slipway.example.html :as html]
            [slipway.principal :as principal]
            [slipway.security :as security]
            [slipway.security.hash :as hash]
            [slipway.server :as server]
            [slipway.test-client :as client]
            [slipway.test-server :as test-server]
            [slipway.user :as user])
  (:import (java.net ConnectException)
           (javax.net.ssl SSLException)
           (org.apache.http ProtocolException)
           (org.eclipse.jetty.security.authentication BasicAuthenticator FormAuthenticator)))

(def of-interest [:protocol-version :status :reason-phrase :body :orig-content-encoding])

(deftest simple

  (try
    (test-server/start!
     #::server{:connectors    [#::http{:port            3000
                                       :http-forwarded? true}
                               #::https{:port                3443
                                        :keystore            "dev-resources/my-keystore.jks"
                                        :keystore-type       "PKCS12"
                                        :keystore-password   "password"
                                        :truststore          "dev-resources/my-truststore.jks"
                                        :truststore-password "password"
                                        :truststore-type     "PKCS12"
                                        :http-forwarded?     true}]
               :handler       {::context/type          ::ee10.context/handler
                               ::ee10.context/servlets [{::ee10.servlet/path-spec "/"
                                                         ::ee10.servlet/servlet   (ee10.servlet/handler
                                                                                   (app/handler ee10.request/logout-user))}]}
               :error-handler app/server-error-handler})

    (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
            :status                200
            :reason-phrase         "OK"
            :orig-content-encoding "gzip"
            :body                  (html/user-page {})}
           (-> (client/do-get "http://localhost:3000/user" {})
               (select-keys of-interest))))

    (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
            :status                200
            :reason-phrase         "OK"
            :orig-content-encoding "gzip"
            :body                  (html/user-page {})}
           (-> (client/do-get "https://localhost:3443/user" {:insecure? true})
               (select-keys of-interest))))

    (finally (test-server/stop!))))

(deftest compression

  (try
    (test-server/start!
     #::server{:connectors    [#::http{:port            3000
                                       :http-forwarded? true}
                               #::https{:port                3443
                                        :keystore            "dev-resources/my-keystore.jks"
                                        :keystore-type       "PKCS12"
                                        :keystore-password   "password"
                                        :truststore          "dev-resources/my-truststore.jks"
                                        :truststore-password "password"
                                        :truststore-type     "PKCS12"
                                        :http-forwarded?     true}]
               :handler       {::context/type          ::ee10.context/handler
                               ::ee10.context/servlets [{::ee10.servlet/path-spec "/"
                                                         ::ee10.servlet/servlet   (ee10.servlet/handler
                                                                                   (app/handler ee10.request/logout-user))}]
                               ::compression/enabled?  nil}
               :error-handler app/server-error-handler})

    (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
            :status                200
            :reason-phrase         "OK"
            :orig-content-encoding "gzip"
            :body                  (html/login-page false)}
           (-> (client/do-get "http" "localhost" 3000 "/login")
               (select-keys of-interest))))

    (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
            :status                200
            :reason-phrase         "OK"
            :orig-content-encoding "gzip"
            :body                  (html/login-page false)}
           (-> (client/do-get "https" "localhost" 3443 "/login" {:insecure? true})
               (select-keys of-interest))))

    (finally (test-server/stop!)))

  (try
    (test-server/start!
     #::server{:connectors    [#::http{:port            3000
                                       :http-forwarded? true}
                               #::https{:port                3443
                                        :keystore            "dev-resources/my-keystore.jks"
                                        :keystore-type       "PKCS12"
                                        :keystore-password   "password"
                                        :truststore          "dev-resources/my-truststore.jks"
                                        :truststore-password "password"
                                        :truststore-type     "PKCS12"
                                        :http-forwarded?     true}]
               :handler       {::context/type          ::ee10.context/handler
                               ::ee10.context/servlets [{::ee10.servlet/path-spec "/"
                                                         ::ee10.servlet/servlet   (ee10.servlet/handler
                                                                                   (app/handler ee10.request/logout-user))}]
                               ::compression/enabled?  true}
               :error-handler app/server-error-handler})

    (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
            :status                200
            :reason-phrase         "OK"
            :orig-content-encoding "gzip"
            :body                  (html/login-page false)}
           (-> (client/do-get "http" "localhost" 3000 "/login")
               (select-keys of-interest))))

    (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
            :status                200
            :reason-phrase         "OK"
            :orig-content-encoding "gzip"
            :body                  (html/login-page false)}
           (-> (client/do-get "https" "localhost" 3443 "/login" {:insecure? true})
               (select-keys of-interest))))

    (finally (test-server/stop!)))

  (try
    (test-server/start!
     #::server{:connectors    [#::http{:port            3000
                                       :http-forwarded? true}
                               #::https{:port                3443
                                        :keystore            "dev-resources/my-keystore.jks"
                                        :keystore-type       "PKCS12"
                                        :keystore-password   "password"
                                        :truststore          "dev-resources/my-truststore.jks"
                                        :truststore-password "password"
                                        :truststore-type     "PKCS12"
                                        :http-forwarded?     true}]
               :handler       {::context/type          ::ee10.context/handler
                               ::ee10.context/servlets [{::ee10.servlet/path-spec "/"
                                                         ::ee10.servlet/servlet   (ee10.servlet/handler
                                                                                   (app/handler ee10.request/logout-user))}]
                               ::compression/enabled?  false}
               :error-handler app/server-error-handler})

    (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
            :status                200
            :reason-phrase         "OK"
            :orig-content-encoding nil
            :body                  (html/login-page false)}
           (-> (client/do-get "http" "localhost" 3000 "/login")
               (select-keys of-interest))))

    (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
            :status                200
            :reason-phrase         "OK"
            :orig-content-encoding nil
            :body                  (html/login-page false)}
           (-> (client/do-get "https" "localhost" 3443 "/login" {:insecure? true})
               (select-keys of-interest))))

    (finally (test-server/stop!))))

(deftest form-authentication

  (try
    (test-server/start!
     #::server{:connectors    [#::http{:port            3000
                                       :http-forwarded? true}
                               #::https{:port                3443
                                        :keystore            "dev-resources/my-keystore.jks"
                                        :keystore-type       "PKCS12"
                                        :keystore-password   "password"
                                        :truststore          "dev-resources/my-truststore.jks"
                                        :truststore-password "password"
                                        :truststore-type     "PKCS12"
                                        :http-forwarded?     true}]
               :handler       {::context/type             ::ee10.context/handler
                               ::ee10.context/servlets    [{::ee10.servlet/path-spec "/"
                                                            ::ee10.servlet/servlet   (ee10.servlet/handler
                                                                                      (app/handler ee10.request/logout-user))}]
                               ::security/handler         :hash
                               ::hash/realm               "slipway"
                               ::hash/user-file           "dev-resources/jaas/hash-realm.properties"
                               ::hash/authenticator       (FormAuthenticator. "/login" "/login-retry" false)
                               ::hash/constraint-mappings app/constraints}
               :error-handler app/server-error-handler})

    (testing "constraints http"

      ;; wrong port / scheme
      (is (thrown? ConnectException (:status (client/do-get "http" "localhost" 2999 ""))))
      (is (thrown? SSLException (:status (client/do-get "https" "localhost" 3000 ""))))

      ;; does not require authentication
      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding nil
              :body                  ""}
             (-> (client/do-get "http" "localhost" 3000 "/up")
                 (select-keys of-interest))))

      ;; requires authentication
      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                302
              :reason-phrase         "Found"
              :orig-content-encoding nil
              :body                  ""}
             (-> (client/do-get "http" "localhost" 3000 "")
                 (select-keys of-interest))))

      (is (= 302 (:status (client/do-get "http" "localhost" 3000 "/"))))
      (is (= 302 (:status (client/do-get "http" "localhost" 3000 "/user"))))

      ;; auth redirect goes to expected login page
      (is (= "http://localhost:3000/login" (get-in (client/do-get "http" "localhost" 3000 "")
                                                   [:headers "Location"])))

      ;; NOTE: this is the test that ForwardedRequestCustomizer is configured and working as expected.
      ;; https://jetty.org/docs/jetty/12.1/operations-guide/protocols/index.html#proxy-forwarded
      ;; Remove {:http-forwarded? true} on the http connector to see this test fail
      (is (= "https://localhost:3000/login" (get-in (client/do-get
                                                     "http://localhost:3000/"
                                                     {:headers {"Forwarded" "for=2.36.72.144:21216;proto=https"}})
                                                    [:headers "Location"])))

      ;; login / login-retry don't redirect
      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"
              :body                  (html/login-page false)}
             (-> (client/do-get "http" "localhost" 3000 "/login")
                 (select-keys of-interest))))

      (is (= 200 (:status (client/do-get "http" "localhost" 3000 "/login-retry"))))

      ;; jetty nukes session and redirects to /login regardless
      (is (= 302 (:status (client/do-get "http" "localhost" 3000 "/logout")))))

    (testing "constraints https"

      ;; wrong port / scheme
      (is (thrown? ConnectException (:status (client/do-get "http" "localhost" 2999 "" {:insecure? true}))))
      (is (thrown? ProtocolException (client/do-get "http" "localhost" 3443 "" {:insecure? true})))

      ;; does not require authentication
      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding nil
              :body                  ""}
             (-> (client/do-get "https" "localhost" 3443 "/up" {:insecure? true})
                 (select-keys of-interest))))

      ;; requires authentication
      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                302
              :reason-phrase         "Found"
              :orig-content-encoding nil
              :body                  ""}
             (-> (client/do-get "https" "localhost" 3443 "" {:insecure? true})
                 (select-keys of-interest))))

      (is (= 302 (:status (client/do-get "https" "localhost" 3443 "/" {:insecure? true}))))
      (is (= 302 (:status (client/do-get "https" "localhost" 3443 "/user" {:insecure? true}))))

      ;; auth redirect goes to expected login page
      (is (= "https://localhost:3443/login" (get-in (client/do-get "https" "localhost" 3443 "" {:insecure? true})
                                                    [:headers "Location"])))

      ;; NOTE: this is the test that ForwardedRequestCustomizer is configured and working as expected.
      ;; https://jetty.org/docs/jetty/12.1/operations-guide/protocols/index.html#proxy-forwarded
      ;; Remove {:http-forwarded? true} on the https connector to see this test fail
      (is (= "http://localhost:3443/login" (get-in (client/do-get
                                                    "https://localhost:3443/"
                                                    {:headers   {"Forwarded" "for=2.36.72.144:21216;proto=http"}
                                                     :insecure? true})
                                                   [:headers "Location"])))

      ;; login / login-retry don't redirect
      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"
              :body                  (html/login-page false)}
             (-> (client/do-get "https" "localhost" 3443 "/login" {:insecure? true})
                 (select-keys of-interest))))

      (is (= 200 (:status (client/do-get "https" "localhost" 3443 "/login-retry" {:insecure? true}))))

      ;; jetty nukes session and redirects to /login regardless
      (is (= 302 (:status (client/do-get "https" "localhost" 3443 "/logout" {:insecure? true})))))

    (testing "login http"

      ;; root without '/' (tests jetty nullPathInfo)
      (is (= {:protocol-version      {:name "HTTP", :major 1, :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"}
             (-> (client/do-login "http" "localhost" 3000 "" "admin" "admin")
                 :ring
                 (select-keys of-interest)
                 (dissoc :body))))                          ;; can't compare home html due to csrf token

      ;; root with '/' (tests jetty nullPathInfo)
      (is (= {:protocol-version      {:name "HTTP", :major 1, :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"}
             (-> (client/do-login "http" "localhost" 3000 "/" "admin" "admin")
                 :ring
                 (select-keys of-interest)
                 (dissoc :body)))))

    (testing "login https"

      ;; root without '/' (tests jetty nullPathInfo)
      (is (= {:protocol-version      {:name "HTTP", :major 1, :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"}
             (-> (client/do-login "https" "localhost" 3443 "" "admin" "admin" {:insecure? true})
                 :ring
                 (select-keys of-interest)
                 (dissoc :body))))                          ;; can't compare home html due to csrf token

      ;; root with '/' (tests jetty nullPathInfo)
      (is (= {:protocol-version      {:name "HTTP", :major 1, :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"}
             (-> (client/do-login "https" "localhost" 3443 "/" "admin" "admin" {:insecure? true})
                 :ring
                 (select-keys of-interest)
                 (dissoc :body)))))

    (testing "wrong-credentials"

      (is (= {:protocol-version      {:name "HTTP", :major 1, :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"
              :body                  (html/login-page true)}
             (-> (client/do-login "http" "localhost" 3000 "/user" "admin" "wrong")
                 :ring
                 (select-keys of-interest))))

      (is (= {:protocol-version      {:name "HTTP", :major 1, :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"
              :body                  (html/login-page true)}
             (-> (client/do-login "https" "localhost" 3443 "/user" "admin" "wrong" {:insecure? true})
                 :ring
                 (select-keys of-interest)))))

    (testing "post-login-redirect"

      (is (= "http://localhost:3000/"
             (client/do-get-login-redirect "http" "localhost" 3000 "" "admin" "admin")))

      (is (= "http://localhost:3000/"
             (client/do-get-login-redirect "http" "localhost" 3000 "/" "admin" "admin")))

      (is (= "http://localhost:3000/user"
             (client/do-get-login-redirect "http" "localhost" 3000 "/user" "admin" "admin")))

      (is (= "https://localhost:3443/"
             (client/do-get-login-redirect "https" "localhost" 3443 "" "admin" "admin" {:insecure? true})))

      (is (= "https://localhost:3443/"
             (client/do-get-login-redirect "https" "localhost" 3443 "/" "admin" "admin" {:insecure? true})))

      (is (= "https://localhost:3443/user"
             (client/do-get-login-redirect "https" "localhost" 3443 "/user" "admin" "admin" {:insecure? true}))))

    (testing "post-login-redirect-null-request-context"

      ;; if we start our session on the login page we have no post-login request context we fallback
      ;; to the default context, this tests a default context is in place in the handler chain
      (is (= "http://localhost:3000/"
             (client/do-get-login-redirect "http" "localhost" 3000 "/login" "admin" "admin")))

      (is (= "https://localhost:3443/"
             (client/do-get-login-redirect "https" "localhost" 3443 "/login" "admin" "admin" {:insecure? true}))))

    (testing "session-continuation"

      (is (= {:protocol-version      {:name "HTTP", :major 1, :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"
              :body                  (html/user-page {::user/identity {::principal/type  ::user/principal
                                                                       ::principal/name  "user"
                                                                       ::user/roles      #{"user"}
                                                                       ::user/expires-at nil}})}
             (let [session (-> (client/do-login "http" "localhost" 3000 "" "user" "password")
                               (select-keys [:cookies]))]
               (-> (client/do-get "http" "localhost" 3000 "/user" session)
                   (select-keys of-interest)))))

      (is (= {:protocol-version      {:name "HTTP", :major 1, :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"
              :body                  (html/user-page {::user/identity {::principal/type  ::user/principal
                                                                       ::principal/name  "user"
                                                                       ::user/roles      #{"user"}
                                                                       ::user/expires-at nil}})}
             (let [session (-> (client/do-login "https" "localhost" 3443 "" "user" "password" {:insecure? true})
                               (merge {:insecure? true}))]
               (-> (client/do-get "https" "localhost" 3443 "/user" session)
                   (select-keys of-interest))))))

    (testing "logout"

      (is (= {:protocol-version {:name "HTTP" :major 1 :minor 1}
              :reason-phrase    "Found"
              :status           302}
             (let [session (-> (client/do-login "http" "localhost" 3000 "" "admin" "admin")
                               (select-keys [:cookies]))]
               (client/do-get "http" "localhost" 3000 "/logout" session)
               (-> (client/do-get "http" "localhost" 3000 "/" session)
                   (select-keys [:protocol-version :status :reason-phrase])))))

      (is (= {:protocol-version {:name "HTTP" :major 1 :minor 1}
              :reason-phrase    "Found"
              :status           302}
             (let [session (-> (client/do-login "https" "localhost" 3443 "" "admin" "admin" {:insecure? true})
                               (select-keys [:cookies])
                               (merge {:insecure? true}))]
               (client/do-get "https" "localhost" 3443 "/logout" session)
               (-> (client/do-get "https" "localhost" 3443 "/" session)
                   (select-keys [:protocol-version :status :reason-phrase]))))))

    (finally (test-server/stop!))))

(deftest basic-authentication-http

  (try
    (test-server/start!
     #::server{:connectors    [#::http{:port            3000
                                       :http-forwarded? true}
                               #::https{:port                3443
                                        :keystore            "dev-resources/my-keystore.jks"
                                        :keystore-type       "PKCS12"
                                        :keystore-password   "password"
                                        :truststore          "dev-resources/my-truststore.jks"
                                        :truststore-password "password"
                                        :truststore-type     "PKCS12"
                                        :http-forwarded?     true}]
               :handler       {::context/type             ::ee10.context/handler
                               ::ee10.context/servlets    [{::ee10.servlet/path-spec "/"
                                                            ::ee10.servlet/servlet   (ee10.servlet/handler
                                                                                      (app/handler ee10.request/logout-user))}]
                               ::security/handler         :hash
                               ::hash/realm               "slipway"
                               ::hash/user-file           "dev-resources/jaas/hash-realm.properties"
                               ::hash/authenticator       (BasicAuthenticator.)
                               ::hash/constraint-mappings app/constraints}
               :error-handler app/server-error-handler})

    (testing "constraints"

      ;; wrong port / scheme
      (is (thrown? ConnectException (:status (client/do-get "http" "localhost" 2999 ""))))
      (is (thrown? SSLException (:status (client/do-get "https" "localhost" 3000 ""))))

      ;; does not require authentication
      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding nil
              :body                  ""}
             (-> (client/do-get "http" "localhost" 3000 "/up")
                 (select-keys of-interest))))

      ;; requires authentication
      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                401
              :reason-phrase         "Unauthorized"
              :orig-content-encoding nil
              :body                  (html/error-page 401 "Server Error" "Unauthorized")}
             (-> (client/do-get "http" "localhost" 3000 "")
                 (select-keys of-interest))))

      (is (= 401 (:status (client/do-get "http" "localhost" 3000 "/"))))
      (is (= 401 (:status (client/do-get "http" "localhost" 3000 "/user")))))

    (testing "credentials provided"

      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"}
             (-> (client/do-get "http" "admin:admin@localhost" 3000 "")
                 (select-keys of-interest)
                 (dissoc :body))))

      (is (= {:protocol-version      {:name "HTTP", :major 1, :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"
              :body                  (html/user-page {::user/identity {::principal/type  ::user/principal
                                                                       ::principal/name  "user"
                                                                       ::user/roles      #{"user"}
                                                                       ::user/expires-at nil}})}
             (-> (client/do-get "http" "user:password@localhost" 3000 "/user")
                 (select-keys of-interest)))))

    (testing "incorrect-password"

      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                401
              :reason-phrase         "Unauthorized"
              :body                  (html/error-page 401 "Server Error" "Unauthorized")
              :orig-content-encoding nil}
             (-> (client/do-get "http" "user:wrong@localhost" 3000 "/user")
                 (select-keys of-interest)))))

    (finally (test-server/stop!))))

(deftest basic-authentication-https

  (try
    (test-server/start!
     #::server{:connectors    [#::http{:port            3000
                                       :http-forwarded? true}
                               #::https{:port                3443
                                        :keystore            "dev-resources/my-keystore.jks"
                                        :keystore-type       "PKCS12"
                                        :keystore-password   "password"
                                        :truststore          "dev-resources/my-truststore.jks"
                                        :truststore-password "password"
                                        :truststore-type     "PKCS12"
                                        :http-forwarded?     true}]
               :handler       {::context/type             ::ee10.context/handler
                               ::ee10.context/servlets    [{::ee10.servlet/path-spec "/"
                                                            ::ee10.servlet/servlet   (ee10.servlet/handler
                                                                                      (app/handler ee10.request/logout-user))}]
                               ::security/handler         :hash
                               ::hash/realm               "slipway"
                               ::hash/user-file           "dev-resources/jaas/hash-realm.properties"
                               ::hash/authenticator       (BasicAuthenticator.)
                               ::hash/constraint-mappings app/constraints}
               :error-handler app/server-error-handler})

    (testing "constraints"

      ;; wrong port / scheme
      (is (thrown? ConnectException (:status (client/do-get "http" "localhost" 2999 "" {:insecure? true}))))
      (is (thrown? ProtocolException (client/do-get "http" "localhost" 3443 "" {:insecure? true})))

      ;; does not require authentication
      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding nil
              :body                  ""}
             (-> (client/do-get "https" "localhost" 3443 "/up" {:insecure? true})
                 (select-keys of-interest))))

      ;; requires authentication
      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                401
              :reason-phrase         "Unauthorized"
              :orig-content-encoding nil
              :body                  (html/error-page 401 "Server Error" "Unauthorized")}
             (-> (client/do-get "https" "localhost" 3443 "" {:insecure? true})
                 (select-keys of-interest))))

      (is (= 401 (:status (client/do-get "https" "localhost" 3443 "/" {:insecure? true}))))
      (is (= 401 (:status (client/do-get "https" "localhost" 3443 "/user" {:insecure? true})))))

    (testing "credentials provided"

      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"}
             (-> (client/do-get "https" "admin:admin@localhost" 3443 "" {:insecure? true})
                 (select-keys of-interest)
                 (dissoc :body))))

      (is (= {:protocol-version      {:name "HTTP", :major 1, :minor 1}
              :status                200
              :reason-phrase         "OK"
              :orig-content-encoding "gzip"
              :body                  (html/user-page {::user/identity {::principal/type  ::user/principal
                                                                       ::principal/name  "user"
                                                                       ::user/roles      #{"user"}
                                                                       ::user/expires-at nil}})}
             (-> (client/do-get "https" "user:password@localhost" 3443 "/user" {:insecure? true})
                 (select-keys of-interest)))))

    (testing "incorrect password"

      (is (= {:protocol-version      {:name "HTTP" :major 1 :minor 1}
              :status                401
              :reason-phrase         "Unauthorized"
              :body                  (html/error-page 401 "Server Error" "Unauthorized")
              :orig-content-encoding nil}
             (-> (client/do-get "https" "user:wrong@localhost" 3443 "/user" {:insecure? true})
                 (select-keys of-interest)))))

    (finally (test-server/stop!))))
