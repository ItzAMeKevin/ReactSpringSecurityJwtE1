import { useCallback, useEffect, useState } from "react";
import fetcher from "@/utils/fetcher.js";
import { getApiErrorKey } from "@/utils/apiError.js";

const SIGNATURE_URL = "/notifications/signature";
const LOADING = { status: "loading", blob: null };

const useSavedSignature = (enabled = true) => {
    const [signature, setSignature] = useState(LOADING);
    const [url, setUrl] = useState(null);

    const reload = useCallback(async () => {
        setSignature(LOADING);
        try {
            const response = await fetcher(SIGNATURE_URL, { cache: "no-store" });
            if (response.status === 404) {
                setSignature({ status: "missing", blob: null });
                return;
            }
            if (!response.ok) {
                setSignature({ status: "error", blob: null });
                return;
            }
            setSignature({ status: "existing", blob: await response.blob() });
        } catch {
            setSignature({ status: "error", blob: null });
        }
    }, []);

    useEffect(() => {
        if (enabled) void reload();
    }, [enabled, reload]);

    useEffect(() => {
        if (!signature.blob) {
            setUrl(null);
            return undefined;
        }
        const objectUrl = URL.createObjectURL(signature.blob);
        setUrl(objectUrl);
        return () => URL.revokeObjectURL(objectUrl);
    }, [signature.blob]);

    const save = useCallback(async (file) => {
        const formData = new FormData();
        formData.append("file", file);
        const response = await fetcher(SIGNATURE_URL, { method: "POST", body: formData });
        if (!response.ok) {
            throw new Error(await getApiErrorKey(response, "maSignature.errors.save"));
        }
        await reload();
    }, [reload]);

    return { status: signature.status, blob: signature.blob, url, save, reload };
};

export default useSavedSignature;
