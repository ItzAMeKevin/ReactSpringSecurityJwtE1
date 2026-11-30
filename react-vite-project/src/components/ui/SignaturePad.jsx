import { useRef } from "react";
import { useTranslation } from "react-i18next";
import { btnTextLink } from "@/styles/classes.js";

const toCanvasPoint = (canvas, event) => {
    const bounds = canvas.getBoundingClientRect();
    return [
        ((event.clientX - bounds.left) / bounds.width) * canvas.width,
        ((event.clientY - bounds.top) / bounds.height) * canvas.height,
    ];
};

const SignaturePad = ({ id, label, onChange }) => {
    const { t } = useTranslation();
    const canvasRef = useRef(null);
    const drawingRef = useRef(false);
    const hasDrawnRef = useRef(false);

    const startDrawing = (event) => {
        const canvas = canvasRef.current;
        drawingRef.current = true;
        hasDrawnRef.current = false;
        canvas.setPointerCapture(event.pointerId);
        const context = canvas.getContext("2d");
        context.lineWidth = 3;
        context.lineCap = "round";
        context.lineJoin = "round";
        context.strokeStyle = "#111827";
        context.beginPath();
        context.moveTo(...toCanvasPoint(canvas, event));
    };

    const draw = (event) => {
        if (!drawingRef.current) return;
        const canvas = canvasRef.current;
        const context = canvas.getContext("2d");
        context.lineTo(...toCanvasPoint(canvas, event));
        context.stroke();
        hasDrawnRef.current = true;
    };

    const stopDrawing = () => {
        if (!drawingRef.current) return;
        drawingRef.current = false;
        if (!hasDrawnRef.current) return;
        canvasRef.current.toBlob(
            (blob) => onChange(blob ? new File([blob], "signature.png", { type: "image/png" }) : null),
            "image/png"
        );
    };

    const clear = () => {
        const canvas = canvasRef.current;
        canvas.getContext("2d").clearRect(0, 0, canvas.width, canvas.height);
        onChange(null);
    };

    return (
        <div className="space-y-2">
            <label htmlFor={id} className="block text-sm font-semibold text-gray-700">
                {label}
            </label>
            <canvas
                id={id}
                ref={canvasRef}
                width={600}
                height={180}
                onPointerDown={startDrawing}
                onPointerMove={draw}
                onPointerUp={stopDrawing}
                onPointerCancel={stopDrawing}
                className="h-36 w-full touch-none rounded border border-gray-300 bg-white"
            />
            <button type="button" onClick={clear} className={btnTextLink}>
                {t("signaturePad.clear")}
            </button>
        </div>
    );
};

export default SignaturePad;
