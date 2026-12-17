import { Routes, Route, Navigate } from "react-router-dom";

import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";
import DashboardPage from "./pages/DashboardPage";
import TransactionsPage from "./pages/TransactionsPage";
import CategoriesPage from "./pages/CategoriesPage";

import ProtectedRoute from "./router/ProtectedRoute";
import DashboardLayout from "./layouts/DashboardLayout";


function App() {

  return (
    <Routes>

      <Route
        path="/login"
        element={<LoginPage />}
      />

      <Route
        path="/register"
        element={<RegisterPage />}
      />


      <Route
        element={
          <ProtectedRoute>
            <DashboardLayout />
          </ProtectedRoute>
        }
      >

        <Route
          path="/dashboard"
          element={<DashboardPage />}
        />

        <Route
          path="/transactions"
          element={<TransactionsPage />}
        />

        <Route
          path="/categories"
          element={<CategoriesPage />}
        />

      </Route>

      {/* The site root goes to the dashboard; ProtectedRoute sends visitors without a token to /login */}
      <Route
        path="/"
        element={<Navigate to="/dashboard" replace />}
      />

      {/* Any unknown path (e.g. a mistyped URL) goes back to the root instead of a blank page */}
      <Route
        path="*"
        element={<Navigate to="/" replace />}
      />

    </Routes>
  );
}


export default App;