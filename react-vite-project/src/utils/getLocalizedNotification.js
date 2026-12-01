const getLocalizedNotification = (notification, t) => {
    const { event, category, message, params = [] } = notification;

    if (event) {
        const typePath = `notifications.types.${event}`;
        const [name, date] = params;
        if (event === "CONTRACT_CREATED" && (!name || !date)) {
            return {
                title: t(`${typePath}.title`),
                message: t(`${typePath}.genericMessage`),
            };
        }
        const interpolation = name
            ? { name, date, title: name, company: date }
            : {};
        const localizedTitle = t(`${typePath}.title`);
        const localizedMessage = t(`${typePath}.message`, interpolation);

        if (
            !localizedTitle.startsWith("notifications.types.") &&
            !localizedMessage.startsWith("notifications.types.")
        ) {
            return {
                title: localizedTitle,
                message: localizedMessage,
            };
        }
    }

    return {
        title: t(`notifications.categories.${category}`),
        message: message ?? "",
    };
};

export default getLocalizedNotification;
