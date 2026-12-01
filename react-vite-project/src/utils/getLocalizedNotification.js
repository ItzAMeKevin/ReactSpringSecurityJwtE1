const PARAM_NAMES_BY_COUNT = {
    1: ["name"],
    2: ["name", "date"],
    3: ["name", "title", "date"],
    4: ["name", "company", "title", "date"],
};

const buildInterpolation = (params) => {
    const names = PARAM_NAMES_BY_COUNT[params.length] ?? [];
    return Object.fromEntries(names.map((paramName, index) => [paramName, params[index]]));
};

const getLocalizedNotification = (notification, t) => {
    const { event, category, message, params = [] } = notification;

    if (event) {
        const typePath = `notifications.types.${event}`;
        const interpolation = buildInterpolation(params);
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
