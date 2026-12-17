(ns slipway.ee10.response
  (:require [ring.core.protocols :as protocols])
  (:import (jakarta.servlet.http HttpServletResponse)))

(defn set-headers
  "Update a HttpServletResponse with a map of headers."
  [^HttpServletResponse response headers]
  (doseq [[key val-or-vals] headers]
    (if (string? val-or-vals)
      (.setHeader response key val-or-vals)
      (doseq [val val-or-vals]
        (.addHeader response key val))))
  ; Some headers must be set through specific methods
  (when-let [content-type (or (get headers "Content-Type") (get headers "content-type"))]
    (.setContentType response content-type)))

(defn update-response
  "Update the Jetty response from a response map"
  [^HttpServletResponse response response-map]
  (let [{:keys [status headers body]} response-map]
    (when status
      (.setStatus response status))
    (set-headers response headers)
    ;; Note: ring.core.protocols/StreamableResponseBody not supported as a body format for async handlers
    ;; See: https://github.com/ring-clojure/ring/issues/491
    (protocols/write-body-to-stream body response-map (.getOutputStream response))))