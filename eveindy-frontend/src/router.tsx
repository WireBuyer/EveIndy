import type { ComponentType } from "react";
import { createBrowserRouter } from "react-router";
import App from "./App";
import { loadBom } from "./features/plans/bomLoader";
import { loadBuildBuy } from "./features/plans/build-buy/buildBuyLoader";
import { loadPlan } from "./features/plans/details/planLoader";
import PlanLoadError from "./features/plans/PlanLoadError";
import NotFound from "./pages/NotFound";
import PageLoading from "./components/PageLoading";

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
      { index: true, ...lazyPage(() => import("./pages/HomePage")) },
      {
        path: "plans",
        ...lazyPage(() => import("./features/plans/PlanListPage")),
      },
      {
        path: "structures",
        ...lazyPage(() => import("./features/structures/StructuresPage")),
      },
      {
        id: "plan",
        path: "plans/:planId",
        errorElement: <PlanLoadError />,
        ...lazyPage(() => import("./features/plans/PlanLayout")),
        children: [
          {
            id: "plan-details",
            index: true,
            loader: loadPlan,
            ...lazyPage(() => import("./features/plans/details/PlanPage")),
          },
          {
            path: "buy",
            loader: loadBuildBuy,
            ...lazyPage(() => import("./features/plans/build-buy/BuildBuyPage")),
          },
          {
            id: "bom",
            loader: loadBom,
            children: [
              {
                path: "edit",
                ...lazyPage(() => import("./features/plans/edit/EditPage")),
              },
              {
                path: "shoppinglist",
                ...lazyPage(
                  () => import("./features/plans/shopping-list/ShoppingListPage"),
                ),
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
