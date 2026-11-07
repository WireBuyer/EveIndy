import type { ComponentType } from "react";
import { createBrowserRouter, Navigate } from "react-router";
import App from "./App";
import { loadBom } from "./features/new/bomLoader";
import { loadBuildBuy } from "./features/new/buildBuyLoader";
import { loadPlan } from "./features/new/planLoader";
import PlanLoadError from "./features/new/PlanLoadError";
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
      { index: true, element: <Navigate to="/plans/" replace /> },
      {
        path: "plans",
        ...lazyPage(() => import("./features/new/PlanListPage")),
      },
      {
        id: "plan",
        path: "plans/:planId",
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
      { path: "*", element: <NotFound /> },
    ],
  },
]);

export default router;
