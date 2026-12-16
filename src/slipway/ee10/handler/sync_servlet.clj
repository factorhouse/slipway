(ns slipway.ee10.handler.sync-servlet
  (:require [clojure.tools.logging :as log]
            [slipway.ee10.request :as request]
            [slipway.ee10.response :as response])
  (:import (jakarta.servlet.http HttpServletRequest HttpServletResponse)
           (org.eclipse.jetty.http HttpStatus)
           (slipway.ee10.handler SyncServletHandler))
  (:gen-class
   :name slipway.ee10.handler.SyncServletHandler
   :extends jakarta.servlet.http.HttpServlet
   :state state
   :init init-state
   :constructors {[clojure.lang.IFn] []}
   :prefix "-"))

;; HttpServlet already has an init method
(defn -init-state
  [handler]
  [[] [handler]])

(defn -doGet
  "Synchronous override for `HttpServlet/doGet`"
  [^SyncServletHandler this ^HttpServletRequest request ^HttpServletResponse response]
  (let [[handler] (.state this)]
    (try
      (let [response-map (handler (request/request-map request response))]
        (response/update-response response response-map))
      (catch Throwable ex
        (log/error ex "Unhandled exception processing HTTP request")
        (.sendError response HttpStatus/INTERNAL_SERVER_ERROR_500 "slipway proxy error")))))