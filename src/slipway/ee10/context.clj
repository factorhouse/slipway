(ns slipway.ee10.context
  (:require [slipway.compression :as compression]
            [slipway.context :as context]
            [slipway.ee10.servlet :as servlet]
            [slipway.ee10.session :as session]
            [slipway.security :as security]
            [slipway.server :as server])
  (:import (org.eclipse.jetty.ee10.servlet ServletContextHandler ServletHolder)
           (org.eclipse.jetty.server Server)))

(defn insert-compression-handler
  [^ServletContextHandler context-handler opts]
  (when-let [compression-handler (compression/handler opts)]
    (.insertHandler context-handler compression-handler)))

(defn set-session-handler
  [^ServletContextHandler context-handler opts]
  (when-let [session-handler (session/handler opts)]
    (.setSessionHandler context-handler session-handler)))

(defn set-security-handler
  [^ServletContextHandler context-handler opts]
  (when-let [security-handler (security/handler opts)]
    (.setSecurityHandler context-handler security-handler)))

(defn set-servlets
  [^ServletContextHandler context-handler {::keys [servlets]}]
  (doseq [servlet-config servlets]
    (let [{:keys [servlet-holder path-spec]} (servlet/holder servlet-config)]
      (.addServlet context-handler ^ServletHolder servlet-holder ^String path-spec))))

(defn handler
  "Request routing is handled in the following order:
     -> Request
     -> ServletContextHandler
     -> SessionHandler (optional)
     -> SecurityHandler (optional)
     -> Servlet (your Clojure code)"
  [opts]
  (let [context-handler (context/base-handler (ServletContextHandler.) opts)]
    (set-session-handler context-handler opts)
    (set-security-handler context-handler opts)
    (set-servlets context-handler opts)
    (insert-compression-handler context-handler opts)
    context-handler))

(comment
  #:slipway.ee10.context{:servlets "a vector of slipway.ee10.servlet configuration"})

(defmethod server/handler ::handler
  [^Server _server opts]
  (handler opts))