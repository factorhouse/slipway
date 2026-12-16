(ns slipway.ee10.servlet
  (:require [clojure.tools.logging :as log])
  (:import (jakarta.servlet.http HttpServlet)
           (org.eclipse.jetty.ee10.servlet ServletHolder)
           (slipway.ee10.handler SyncServletHandler)))

(defn handler
  [app-handler]
  (SyncServletHandler. app-handler))

(defn holder
  [{::keys [servlet path-spec async-supported?]}]
  (let [servlet-holder (ServletHolder. ^HttpServlet servlet)]
    (when async-supported?
      (log/debug "servlet at path %s is async-supported? true" path-spec)
      (.setAsyncSupported servlet-holder true))
    {:servlet-holder servlet-holder
     :path-spec      path-spec}))