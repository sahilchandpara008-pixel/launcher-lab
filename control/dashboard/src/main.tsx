import React from "react";
import ReactDOM from "react-dom/client";
import { BrowserRouter } from "react-router-dom";
import App from "./App";
import { ConfirmProvider, ToastProvider } from "./components/ui";
import "./index.css";

const saved = (() => { try { return localStorage.getItem("rh-theme"); } catch { return null; } })();
document.documentElement.classList.toggle("dark", saved !== "light");

ReactDOM.createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <BrowserRouter>
      <ToastProvider><ConfirmProvider><App /></ConfirmProvider></ToastProvider>
    </BrowserRouter>
  </React.StrictMode>,
);
