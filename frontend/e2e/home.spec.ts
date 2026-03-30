import { test, expect } from "@playwright/test";

test.describe("Home Page", () => {
    test("should display the platform heading", async ({ page }) => {
        await page.goto("/");
        await expect(page.getByRole("heading", { level: 1 })).toHaveText(
            "Continuous Delivery Platform",
        );
    });

    test("should display the status indicator", async ({ page }) => {
        await page.goto("/");
        await expect(page.getByRole("status")).toContainText(
            "All systems operational",
        );
    });

    test("should have correct page title", async ({ page }) => {
        await page.goto("/");
        await expect(page).toHaveTitle(/Continuous Delivery Platform/);
    });
});
