const DevFillButtons = ({ cases }) => {
    if (!import.meta.env.DEV) return null;

    return (
        <div className="mb-3 flex flex-wrap items-center gap-2 rounded border border-dashed border-yellow-500 bg-yellow-50 px-2 py-1 text-xs">
            <span className="font-bold text-yellow-800">DEV</span>
            {cases.map(({ label, run }) => (
                <button
                    key={label}
                    type="button"
                    onClick={(event) => run(event.currentTarget)}
                    className="rounded border border-yellow-600 bg-white px-2 py-0.5 font-semibold text-yellow-900 hover:bg-yellow-100"
                >
                    {label}
                </button>
            ))}
        </div>
    );
};

export default DevFillButtons;
