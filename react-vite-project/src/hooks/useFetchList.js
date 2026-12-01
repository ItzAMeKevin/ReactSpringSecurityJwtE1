import { useCallback, useEffect, useState } from "react";
import fetcher from "@/utils/fetcher.js";

const useFetchList = (url) => {
    const [items, setItems] = useState([]);
    const [status, setStatus] = useState("loading");

    const reload = useCallback(async () => {
        setStatus("loading");
        try {
            const response = await fetcher(url);
            if (!response.ok) {
                setStatus("error");
                return;
            }
            const data = await response.json();
            setItems(Array.isArray(data) ? data : []);
            setStatus("loaded");
        } catch (error) {
            console.error(`Erreur lors du chargement de ${url} :`, error);
            setStatus("error");
        }
    }, [url]);

    const refresh = useCallback(async () => {
        try {
            const response = await fetcher(url);
            if (!response.ok) return;
            const data = await response.json();
            setItems(Array.isArray(data) ? data : []);
        } catch (error) {
            console.error(`Erreur lors de l'actualisation de ${url} :`, error);
        }
    }, [url]);

    useEffect(() => {
        void reload();
    }, [reload]);

    const removeById = useCallback(
        (id) => setItems((current) => current.filter((item) => item.id !== id)),
        []
    );

    const updateById = useCallback(
        (id, changes) => setItems((current) => current.map((item) => (item.id === id ? { ...item, ...changes } : item))),
        []
    );

    const count = status === "loaded" ? items.length : null;

    return { items, setItems, status, reload, refresh, removeById, updateById, count };
};

export default useFetchList;
