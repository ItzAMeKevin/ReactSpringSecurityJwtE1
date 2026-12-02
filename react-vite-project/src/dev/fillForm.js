const setNativeValue = (element, value) => {
    const prototype = Object.getPrototypeOf(element);
    Object.getOwnPropertyDescriptor(prototype, "value").set.call(element, value);
};

/** Fills a form by field name, firing the events React listens to (works for controlled and uncontrolled inputs). */
export const fillForm = (form, values) => {
    Object.entries(values).forEach(([name, value]) => {
        const field = form.elements[name];
        if (!field) return;
        setNativeValue(field, value);
        field.dispatchEvent(new Event(field.tagName === "SELECT" ? "change" : "input", { bubbles: true }));
    });
};
