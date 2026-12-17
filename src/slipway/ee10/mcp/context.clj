(ns slipway.ee10.mcp.context
  (:require [slipway.compression :as compression]
            [slipway.context :as context]
            [slipway.ee10.context :as ee10.context]
            [slipway.ee10.mcp :as mcp]
            [slipway.ee10.servlet :as ee10.servlet])
  (:import (org.eclipse.jetty.server Server)))

(defn config
  [opts mcp-servlet path-spec]
  (merge opts
         ;; TODO: compression for MCP endpoints is disabled, keep an eye on compression support and MCP.
         ;; See: https://github.com/openai/codex/issues/37228
         ;; and: https://github.com/openai/codex/issues/37228#issuecomment-6344480047
         #::compression{:enabled? false}
         #::ee10.context{:servlets [#::ee10.servlet{:servlet         mcp-servlet
                                                    :path-spec       path-spec
                                                    :async-supported true}]}))

(defn handler
  [opts]
  (let [mcp-servlet (mcp/transport opts)
        path-spec   (::context/path opts)]
    (ee10.context/handler (config opts mcp-servlet path-spec))))

(defmethod context/handler ::handler
  [^Server _server opts]
  (handler opts))