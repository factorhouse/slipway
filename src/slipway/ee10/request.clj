(ns slipway.ee10.request
  (:require [clojure.string :as str]
            [clojure.tools.logging :as log]
            [slipway.request :as request]
            [slipway.user :as user])
  (:import (jakarta.servlet.http HttpServletRequest HttpServletResponse)
           (java.time Instant)
           (java.util Locale)
           (org.eclipse.jetty.ee10.servlet ServletContextRequest)))

(defn get-headers
  "Creates a name/value map of all the request headers."
  [^HttpServletRequest request]
  (reduce
   (fn [headers ^String name]
     (assoc headers
            (.toLowerCase name Locale/ENGLISH)
            (->> (.getHeaders request name)
                 (enumeration-seq)
                 (str/join ","))))
   {}
   (enumeration-seq (.getHeaderNames request))))

(defn get-content-length
  "Returns the content length, or nil if there is no content."
  [^HttpServletRequest request]
  (let [length (.getContentLength request)]
    (when (>= length 0) length)))

(defn get-client-cert
  "Returns the SSL client certificate of the request, if one exists."
  [^HttpServletRequest request]
  (first (.getAttribute request "jakarta.servlet.request.X509Certificate")))

(defn ring-like-map
  "Create a ring-like request map from a Jetty request"
  [^HttpServletRequest request]
  {:server-port        (.getServerPort request)
   :server-name        (.getServerName request)
   :remote-addr        (.getRemoteAddr request)
   :uri                (.getRequestURI request)
   :query-string       (.getQueryString request)
   :scheme             (keyword (.getScheme request))
   :request-method     (keyword (.toLowerCase (.getMethod request) Locale/ENGLISH))
   :protocol           (.getProtocol request)
   :headers            (get-headers request)
   :content-type       (.getContentType request)
   :content-length     (get-content-length request)
   :character-encoding (.getCharacterEncoding request)
   :ssl-client-cert    (get-client-cert request)
   :body               (.getInputStream request)})

(defn authenticated-user
  [^HttpServletRequest request]
  (when-let [^ServletContextRequest context-request (ServletContextRequest/getServletContextRequest request)]
    (request/authenticated-user context-request)))

(defn request-map
  [^HttpServletRequest request ^HttpServletResponse response]
  (merge (ring-like-map request)
         {::request       request
          ::response      response
          ::user/identity (authenticated-user request)}))

(extend-protocol request/HasURIContext

  HttpServletRequest
  (uri-context [request]
    (when-let [^ServletContextRequest context-request (ServletContextRequest/getServletContextRequest request)]
      (request/uri-context context-request))))

(defn user
  [request-map]
  (::user/identity request-map))

(defn user-type
  [request-map]
  (user/type (user request-map)))

(defn user-name
  [request-map]
  (user/name (user request-map)))

(defn user-roles
  [request-map]
  (user/roles (user request-map)))

(defn user-expires-in
  ([request-map]
   (user/expires-in (user request-map) (Instant/now)))
  ([request-map ^Instant at]
   (user/expires-in (user request-map) at)))

(defn user-expired?
  ([request-map]
   (user/expired? (user request-map) (Instant/now)))
  ([request-map ^Instant at]
   (user/expired? (user request-map) at)))

(defn invalidate-session
  [{::keys [^HttpServletRequest request]}]
  (try
    (some-> (.getSession request false) (.invalidate))
    (catch Exception ex
      (log/debug ex "invalidate user error"))))

(defn logout-user
  [{::keys [^HttpServletRequest request] :as request-map}]
  (when request
    (try
      (log/debug "logout" (user-type request-map) (user-name request-map))
      (.logout request)
      (invalidate-session request-map)
      (catch Exception ex
        (log/debug ex "logout user error")))))