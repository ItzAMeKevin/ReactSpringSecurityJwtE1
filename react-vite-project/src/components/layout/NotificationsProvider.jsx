import useNotifications from "@/hooks/useNotifications.js";
import { NotificationsContext } from "@/hooks/useSharedNotifications.js";

const NotificationsProvider = ({ enabled, role, children }) => {
    const notifications = useNotifications(enabled, role);
    return <NotificationsContext.Provider value={notifications}>{children}</NotificationsContext.Provider>;
};

export default NotificationsProvider;
