(ns slipway.ee10.mcp.context
  (:require [slipway.context :as context]
            [slipway.ee10.context :as ee10.context]
            [slipway.ee10.servlet :as ee10.servlet]
            [slipway.mcp :as mcp]
            [slipway.server :as server])
  (:import (org.eclipse.jetty.server Server)))

(defn handler
  [opts]
  (let [mcp-servlet (mcp/transport opts)
        path-spec   (::context/path opts)]
    (ee10.context/handler (assoc opts
                                 ::ee10.context/servlets
                                 [{::ee10.servlet/servlet         mcp-servlet
                                   ::ee10.servlet/path-spec       path-spec
                                   ::ee10.servlet/async-supported true}]))))

(defmethod server/handler ::handler
  [^Server _server opts]
  (handler opts))