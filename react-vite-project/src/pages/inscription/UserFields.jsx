import { useTranslation } from "react-i18next";
import Field from "@/components/ui/Field";
import MatriculeProgrammeFields from "@/pages/inscription/MatriculeProgrammeFields.jsx";
import EmployerFields from "@/pages/inscription/EmployerFields.jsx";

const UserFields = ({ role, errors, programmes }) => {
  const { t } = useTranslation();

  return (
    <>
        <>
            <Field label={t("inscription.fields.nom")} name="nom" error={errors.nom} />
            <Field label={t("inscription.fields.prenom")} name="prenom" error={errors.prenom} />
        </>
      <Field label={t("inscription.fields.courriel")} name="courriel" type="email" error={errors.courriel} />
      <Field label={t("inscription.fields.motDePasse")} name="motDePasse" type="password" error={errors.motDePasse} />
      <Field label={t("inscription.fields.confirmation")} name="confirmation" type="password" error={errors.confirmation} />
      {(role === "student" || role === "manager") && <MatriculeProgrammeFields errors={errors} programmes={programmes} />}
      {role === "employer" && <EmployerFields errors={errors} />}
    </>
  );
};

export default UserFields;
