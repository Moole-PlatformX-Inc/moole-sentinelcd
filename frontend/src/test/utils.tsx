import React, { type ReactElement } from "react";
import { render, type RenderOptions } from "@testing-library/react";
import userEvent from "@testing-library/user-event";

/**
 * Custom render wrapper that includes all application providers.
 * Extend AllProviders when adding context providers (theme, auth, etc).
 */
function AllProviders({ children }: { children: React.ReactNode }) {
    return <>{children}</>;
}

/**
 * Custom render function that wraps the component in all application providers.
 * Returns the render result plus a pre-configured userEvent instance.
 *
 * @param ui - React element to render
 * @param options - Additional render options
 * @returns render result with user event helper
 */
function customRender(
    ui: ReactElement,
    options?: Omit<RenderOptions, "wrapper">,
) {
    const user = userEvent.setup();
    return {
        user,
        ...render(ui, { wrapper: AllProviders, ...options }),
    };
}

export * from "@testing-library/react";
export { customRender as render };
