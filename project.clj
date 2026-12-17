(defproject io.factorhouse/slipway-jetty12 "2.1.18"

  :description "A Clojure Companion for Jetty 12.1"

  :url "https://github.com/factorhouse/slipway"

  :license {:name "Apache 2.0 License"
            :url  "https://github.com/factorhouse/slipway/blob/main/LICENSE"}

  :profiles {:dev      {:dependencies   [[clj-kondo "2026.12.07" :exclusions [org.clojure/tools.reader]] ;; conflict with sente
                                         [clj-http "3.13.1" :exclusions [commons-io]] ;; later version in reitit-ring
                                         [ch.qos.logback/logback-classic "1.6.8" :exclusions [org.slf4j/slf4j-api]] ;; conflict with jetty-server 12.1.16
                                         [hiccup "2.0.0"]
                                         [ring/ring-core "1.15.6"]
                                         [ring/ring-anti-forgery "1.4.0"]
                                         [metosin/reitit-ring "0.11.0"]]
                        :resource-paths ["dev-resources"]
                        :plugins        [[dev.weavejester/lein-cljfmt "0.16.4"]]}
             :pedantic {:pedantic? :abort}}

  :aliases {"check"  ["with-profile" "+pedantic" "check"]
            "kondo"  ["with-profile" "+pedantic" "run" "-m" "clj-kondo.main" "--lint" "src:test/integration:test/unit" "--parallel"]
            "fmt"    ["with-profile" "+pedantic" "cljfmt" "check"]
            "fmtfix" ["with-profile" "+pedantic" "cljfmt" "fix"]}

  :aot [slipway.handler.sync-handler
        slipway.handler.json-error-handler
        slipway.security.oidc.jwt.processor
        slipway.security.oidc.user.principal
        slipway.security.oauth2.rfc9728.error-handler
        slipway.ee10.handler.sync-servlet]

  :dependencies [[org.clojure/clojure "1.12.8"]
                 [org.clojure/tools.logging "1.3.2"]
                 [org.ring-clojure/ring-core-protocols "1.15.6"]
                 [com.taoensso/sente "1.17.0"]
                 [com.nimbusds/nimbus-jose-jwt "10.11.1"]
                 [org.eclipse.jetty/jetty-server "12.1.16"]
                 [org.eclipse.jetty/jetty-session "12.1.16"]
                 [org.eclipse.jetty/jetty-security "12.1.16"]
                 [org.eclipse.jetty/jetty-openid "12.1.16"]
                 [org.eclipse.jetty.websocket/jetty-websocket-jetty-api "12.1.16"]
                 [org.eclipse.jetty.websocket/jetty-websocket-jetty-server "12.1.16"]
                 [org.eclipse.jetty.compression/jetty-compression-server "12.1.16"]
                 [org.eclipse.jetty.compression/jetty-compression-gzip "12.1.16"]

                 ;; MCP specific libraries, these will be broken out into separate projects shortly.
                 ;; Servlet-API and Jetty-Servlet to 6.1.0 and ee11 shortly.
                 [jakarta.servlet/jakarta.servlet-api "6.0.0" :scope "provided"]
                 [org.eclipse.jetty.ee10/jetty-ee10-servlet "12.1.16"]
                 [io.modelcontextprotocol.sdk/mcp-core "2.2.1"]]

  :source-paths ["src"]
  :java-source-paths ["src-java"]

  :test-paths ["test/unit" "test/integration"]

  :javac-options ["--release" "17"])
