import type { ComponentType } from "react";
import { createBrowserRouter, Navigate } from "react-router";
import App from "./App";
import PlanLayout from "./features/plans/PlanLayout";
import NotFound from "./pages/NotFound";
import PageLoading from "./pages/PageLoading";

function lazyPage(load: () => Promise<{ default: ComponentType }>) {
  return {
    lazy: async () => ({ Component: (await load()).default }),
    HydrateFallback: PageLoading,
  };
}

const router = createBrowserRouter([
  {
    path: "/",
    element: <App />,
    children: [
      { index: true, element: <Navigate to="/plan/" replace /> },
      { path: "plans", element: <Navigate to="/plan/" replace /> },
      {
        path: "plan",
        ...lazyPage(() => import("./features/new/PlanListPage")),
      },
      {
        path: "plan/:planId",
        ...lazyPage(() => import("./features/new/PlanPage")),
      },
      { path: "oldplan", element: <Navigate to="/oldplan/1/" replace /> },
      {
        path: "oldplan/:planId",
        element: <PlanLayout />,
        children: [
          {
            index: true,
            ...lazyPage(() => import("./features/plans/Plans")),
          },
          {
            path: "edit",
            ...lazyPage(() => import("./features/plans/EditPage")),
          },
          {
            path: "shopping",
            ...lazyPage(() => import("./features/plans/ShoppingListPage")),
          },
        ],
      },
      { path: "*", element: <NotFound /> },
    ],
  },
]);

export default router;
