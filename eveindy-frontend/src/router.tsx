import type { ComponentType } from "react";
import { createBrowserRouter, Navigate } from "react-router";
import App from "./App";
import { loadBom } from "./features/new/bomLoader";
import { loadBuildBuy } from "./features/new/buildBuyLoader";
import { loadPlan } from "./features/new/planLoader";
import PlanLoadError from "./features/new/PlanLoadError";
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
        id: "plan",
        path: "plan/:planId",
        errorElement: <PlanLoadError />,
        ...lazyPage(() => import("./features/new/PlanLayout")),
        children: [
          {
            id: "plan-details",
            index: true,
            loader: loadPlan,
            ...lazyPage(() => import("./features/new/PlanPage")),
          },
          {
            path: "buy",
            loader: loadBuildBuy,
            ...lazyPage(() => import("./features/new/BuildBuyPage")),
          },
          {
            id: "bom",
            loader: loadBom,
            children: [
              {
                path: "edit",
                ...lazyPage(() => import("./features/new/edit/EditPage")),
              },
              {
                path: "shoppinglist",
                ...lazyPage(() => import("./features/new/ShoppingListPage")),
              },
            ],
          },
        ],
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
