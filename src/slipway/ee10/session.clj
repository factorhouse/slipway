(ns slipway.ee10.session
  (:require [slipway.session :as session])
  (:import (org.eclipse.jetty.ee10.servlet SessionHandler)))

(defn handler ^SessionHandler
  [opts]
  (session/base-handler (SessionHandler.) opts))