(ns slipway.ee10.mcp
  (:require [clojure.tools.logging :as log]
            [slipway.context :as context])
  (:import (io.modelcontextprotocol.json McpJsonDefaults)
           (io.modelcontextprotocol.modern.server.transport HttpServletMcpTransport)))

(defn transport ^HttpServletMcpTransport
  [{::keys [server json-mapper context-extractor http-header-validator max-request-size
            keep-alive-interval error-statuses]
    :or    {json-mapper (McpJsonDefaults/getMapper)}
    :as    opts}]
  (let [path (or (::context/path opts) "/")]                ;; same default path applied as slipway.context/path
    (log/debugf "starting MCP server at %s" path)
    (let [transport (-> (HttpServletMcpTransport/builder server)
                        (.jsonMapper json-mapper)
                        (.endpoint path))]
      (some->> context-extractor (.contextExtractor transport))
      (some->> max-request-size (.maxRequestSize transport))
      (some->> http-header-validator (.httpHeaderValidator transport))
      (some->> keep-alive-interval (.keepAliveInterval transport))
      (doseq [[code status] error-statuses]
        (.errorStatus transport code status))
      (.build transport))))

(comment
  #:slipway.mcp{:server                "a concrete McpServer"
                :json-mapper           "a concrete McpJsonMapper, nil for default impl"
                :context-extractor     "a concrete McpTransportContextExtractor, nil for auth-extractor imple"
                :http-header-validator "a concrete ServerHttpHeaderValidator, nil for default impl"
                :max-request-size      "MCP request max-request-size"
                :keep-alive-interval   "MCP keep aliver interval"
                :error-statuses        "a map of error-code to http-status"})

