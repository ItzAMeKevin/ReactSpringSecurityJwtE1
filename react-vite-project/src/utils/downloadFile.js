import fetcher from "@/utils/fetcher.js";
import { getApiErrorKey } from "@/utils/apiError.js";

const fetchBlob = async (url) => {
    const response = await fetcher(url);
    if (!response.ok) {
        throw new Error(await getApiErrorKey(response));
    }
    return response.blob();
};

export const fetchBlobUrl = async (url) => URL.createObjectURL(await fetchBlob(url));

export const base64ToBlob = (base64, type) =>
    new Blob([Uint8Array.from(atob(base64), (character) => character.charCodeAt(0))], { type: type || "application/pdf" });

export const saveBlob = (blob, filename) => {
    const blobUrl = URL.createObjectURL(blob);
    const link = document.createElement("a");
    try {
        link.href = blobUrl;
        link.download = filename;
        document.body.appendChild(link);
        link.click();
    } finally {
        document.body.removeChild(link);
        URL.revokeObjectURL(blobUrl);
    }
};

export const downloadFile = async (url, filename) => saveBlob(await fetchBlob(url), filename);
