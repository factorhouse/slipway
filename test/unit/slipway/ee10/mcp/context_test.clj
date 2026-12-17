(ns slipway.ee10.mcp.context-test
  (:require [clojure.test :refer [deftest is]]
            [slipway.ee10.mcp.context :as context]))

(deftest config

  ;; compression is disabled for the MCP context-handler, see notes in impl.
  (is (= {:slipway.compression/enabled?  false
          :slipway.ee10.context/servlets [#:slipway.ee10.servlet{:async-supported true
                                                                 :servlet         "a-servlet"
                                                                 :path-spec       "/some-mcp-path"}]}
         (context/config {} "a-servlet" "/some-mcp-path"))))