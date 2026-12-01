import { useEffect, useMemo, useState } from "react";
import { useOutletContext } from "react-router-dom";
import { useTranslation } from "react-i18next";
import DashboardSection from "@/components/layout/DashboardSection.jsx";
import FilterCards from "@/components/ui/FilterCards.jsx";
import ContractListItem from "@/dashboards/manager/components/ContractListItem.jsx";
import { CONTRACT_STATES, countByContractState, getContractStateKey } from "@/dashboards/manager/contractStates.js";
import useHighlightWhenNotified from "@/hooks/useHighlightWhenNotified.js";
import { textMuted } from "@/styles/classes.js";

const ManagerContractSection = () => {
    const { t } = useTranslation();
    const { candidatures, onContractGenerated } = useOutletContext();
    const [stateFilter, setStateFilter] = useState(null);
    const { highlightProps } = useHighlightWhenNotified();

    useEffect(() => {
        void candidatures.refresh();
    }, [candidatures.refresh]);

    const contracts = useMemo(
        () => candidatures.items.filter(({ status }) => getContractStateKey(status)),
        [candidatures.items]
    );
    const counts = useMemo(() => countByContractState(contracts), [contracts]);
    const filtered = useMemo(
        () => (stateFilter ? contracts.filter(({ status }) => getContractStateKey(status) === stateFilter) : contracts),
        [contracts, stateFilter]
    );
    const options = CONTRACT_STATES.map(({ key }) => ({
        key,
        label: t(`gestionnaireContrats.states.${key}`),
        count: counts[key],
    }));

    return (
        <DashboardSection
            title={t("gestionnaireContrats.title")}
            status={candidatures.status}
            isEmpty={contracts.length === 0}
            loadingText={t("candidatureTracking.loading")}
            errorText={t("candidatureTracking.errors.loadingFailed")}
            emptyText={t("gestionnaireContrats.empty")}
        >
            <FilterCards
                options={options}
                value={stateFilter}
                onChange={setStateFilter}
                ariaLabel={t("gestionnaireContrats.filterLabel")}
                columnsClass="md:grid-cols-3"
            />
            {filtered.length === 0 ? (
                <p className={`${textMuted} py-8 text-center`}>{t(`gestionnaireContrats.emptyStates.${stateFilter}`)}</p>
            ) : (
                filtered.map((candidature) => (
                    <ContractListItem
                        key={candidature.id}
                        candidature={candidature}
                        onContractGenerated={onContractGenerated}
                        {...highlightProps("contract", candidature.id)}
                    />
                ))
            )}
        </DashboardSection>
    );
};

export default ManagerContractSection;
