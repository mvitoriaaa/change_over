// @ts-ignore
export const scrollToId = (elementId: string, containerId?: string) => {
  if (typeof window === "undefined") return;

  setTimeout(() => {
    if (containerId) {
      const container = document.getElementById(containerId);
      const element = container?.querySelector<HTMLElement>(`#${elementId}`);

      if (!container || !element) return;

      const containerRect = container.getBoundingClientRect();
      const elementRect = element.getBoundingClientRect();
      const containerCenter = containerRect.top + containerRect.height / 2;
      const elementCenter = elementRect.top + elementRect.height / 2;
      const offset = elementCenter - containerCenter;

      container.scrollTo({
        top: container.scrollTop + offset,
        behavior: "smooth",
      });
      return;
    }

    const element = document.getElementById(elementId);
    element?.scrollIntoView({ behavior: "smooth", block: "center" });
  }, 100);
};
