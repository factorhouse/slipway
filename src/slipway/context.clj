(ns slipway.context
  (:require [clojure.tools.logging :as log]
            [slipway.compression :as compression]
            [slipway.security :as security]
            [slipway.security.hash]
            [slipway.security.jaas]
            [slipway.security.oidc]
            [slipway.security.oidc.authorization-code-flow]
            [slipway.security.oidc.client-credentials-flow]
            [slipway.session :as session]
            [slipway.websockets :as websockets])
  (:import (org.eclipse.jetty.server Handler Server)
           (org.eclipse.jetty.server.handler ContextHandler ContextHandlerCollection)
           (slipway.handler SyncHandler)))

(defn application-handler
  [app-handler opts]
  (if app-handler
    (SyncHandler. app-handler (websockets/path-spec opts))
    (throw (ex-info "required app-handler is nil" {}))))

(defn wrap-websockets
  [handler context-handler server app-handler opts]
  (if-let [ws-handler (websockets/handler server context-handler app-handler opts)]
    (doto ws-handler (.setHandler handler))
    handler))

(defn wrap-session
  "In some circumstances a server may be configured without a SessionHandler
   For example a stateless API with OIDC client-credentials authorization flow"
  [^Handler security-handler opts]
  (if-let [session-handler (session/handler opts)]
    (doto session-handler (.setHandler security-handler))
    security-handler))

(defn wrap-security-and-session
  "We only wrap the session handler if you definitely have a security handler
   Anonymous sessions are not supported by this context handler"
  [handler opts]
  (if-let [security-handler (security/handler opts)]
    (do (.setHandler security-handler ^Handler handler)
        (wrap-session security-handler opts))
    handler))

(defn wrap-compression
  [handler opts]
  (if-let [compression-handler (compression/handler opts)]
    (doto compression-handler (.setHandler handler))
    handler))

(defn base-handler
  [^ContextHandler context-handler
   {::keys [path null-path-info? virtual-hosts error-handler]
    :or    {path "/"}}]
  (log/debugf "creating context-handler, path %s, null-path-info? %s, virtual-hosts? %s, error-handler? %s"
              path null-path-info? (some? virtual-hosts) (some? error-handler))
  (.setContextPath context-handler path)
  (.setAllowNullPathInContext context-handler (not (false? null-path-info?)))
  (some->> virtual-hosts (.setVirtualHosts context-handler))
  (some->> error-handler (.setErrorHandler context-handler))
  context-handler)

(defn context-handler
  "Request routing is handled in the following order:
     -> Request
     -> ContextHandler
     -> CompressionHandler (optional)
     -> SessionHandler (optional)
     -> SecurityHandler (optional)
     -> WebsocketHandler (optional)
     -> SyncHandler
     -> ApplicationHandler (your Clojure code)"
  [^Server server {::keys [app-handler] :as opts}]
  (let [context-handler     (base-handler (ContextHandler.) opts)
        application-handler (-> (application-handler app-handler opts)
                                (wrap-websockets context-handler server app-handler opts)
                                (wrap-security-and-session opts)
                                (wrap-compression opts))]
    (.setHandler context-handler ^Handler application-handler)
    context-handler))

(comment
  #:slipway.context{:type            "the dispatch value for context handler implementation :default is :slipway.context/handler"
                    :path            "the context path, default '/'"
                    :app-handler     "the application-handler of this context-handler"
                    :null-path-info? "true if /path is not redirected to /path/, default true"
                    :virtual-hosts   "a list of ^String virtual hosts for the context"
                    :error-handler   "the error-handler used by this context-handler for context level errors"
                    :handlers        "a sequence of [:slipway.context], when used with ::server/handler of ::context/handler-collection"})

(defmulti ^Handler handler (fn [_server opts] (::type opts)))

(defmethod handler :default
  [^Server server opts]
  (context-handler server opts))

(defmethod handler ::handler-collection
  [^Server server opts]
  (log/debugf "creating context-handler collection with [%s] handlers" (count opts))
  (ContextHandlerCollection. (into-array ContextHandler (map (partial handler server) (::handlers opts)))))