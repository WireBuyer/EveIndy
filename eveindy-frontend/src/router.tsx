import type { ComponentType } from "react";
import { createBrowserRouter, redirect } from "react-router";
import App from "./App";
import RouteLoadError from "./components/RouteLoadError";
import { loadBom } from "./features/plans/bomLoader";
import { loadBuildBuy } from "./features/plans/build-buy/buildBuyLoader";
import { loadPlanEditor } from "./features/plans/editor/planLoader";
import { loadStructure } from "./features/structures/structureLoader";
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
        path: "ore-calculator",
        ...lazyPage(
          () => import("./features/ore-calculator/OreCalculatorPage"),
        ),
      },
      {
        path: "plans",
        ...lazyPage(() => import("./features/plans/PlanListPage")),
      },
      {
        path: "structures",
        ...lazyPage(() => import("./features/structures/StructuresPage")),
      },
      {
        path: "research",
        ...lazyPage(() => import("./features/research/ResearchPage")),
      },
      {
        path: "structures/:structureId",
        loader: loadStructure,
        errorElement: <RouteLoadError title="Could not load this structure" />,
        ...lazyPage(() => import("./features/structures/StructurePage")),
      },
      {
        id: "plan",
        path: "plans/:planId",
        errorElement: <RouteLoadError title="Could not load this plan" />,
        ...lazyPage(() => import("./features/plans/PlanLayout")),
        children: [
          {
            path: "edit",
            loader: ({ params }) =>
              redirect(`/plans/${encodeURIComponent(params.planId!)}/`),
          },
          {
            path: "buy",
            loader: loadBuildBuy,
            ...lazyPage(
              () => import("./features/plans/build-buy/BuildBuyPage"),
            ),
          },
          {
            id: "bom",
            loader: loadBom,
            children: [
              {
                path: "ore",
                ...lazyPage(() => import("./features/plans/ore/PlanOrePage")),
              },
              {
                id: "plan-editor",
                index: true,
                loader: loadPlanEditor,
                // Reload metadata on entry and plan changes; mutations refresh only the calculation.
                shouldRevalidate: ({ currentParams, nextParams }) =>
                  currentParams.planId !== nextParams.planId,
                ...lazyPage(() => import("./features/plans/editor/PlanPage")),
              },
              {
                path: "shoppinglist",
                ...lazyPage(
                  () =>
                    import("./features/plans/shopping-list/ShoppingListPage"),
                ),
              },
              {
                path: "prices",
                ...lazyPage(() => import("./features/plans/prices/PricesPage")),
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
