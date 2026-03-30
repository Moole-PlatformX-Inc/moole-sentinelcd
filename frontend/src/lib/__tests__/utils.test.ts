import { describe, it, expect } from "vitest";
import { cn } from "@/lib/utils";

describe("cn utility", () => {
    it("merges class names", () => {
        expect(cn("foo", "bar")).toBe("foo bar");
    });

    it("handles conditional classes", () => {
        expect(cn("base", false && "hidden", "visible")).toBe("base visible");
    });

    it("resolves tailwind conflicts by keeping the last value", () => {
        expect(cn("text-red-500", "text-blue-500")).toBe("text-blue-500");
    });

    it("returns empty string when no inputs", () => {
        expect(cn()).toBe("");
    });

    it("handles undefined and null values", () => {
        expect(cn("base", undefined, null, "end")).toBe("base end");
    });

    it("handles array inputs", () => {
        expect(cn(["foo", "bar"])).toBe("foo bar");
    });

    it("handles object inputs for conditional classes", () => {
        expect(cn({ hidden: true, visible: false })).toBe("hidden");
    });

    it("deduplicates identical classes", () => {
        expect(cn("p-4", "p-4")).toBe("p-4");
    });
});
