import {useEffect, useState, useRef} from "react";
import {useTranslation} from "react-i18next";
import {useLocation} from "react-router-dom";
import api from "../../../utils/api.js";
import DropdownSelect from "../../DropdownSelect.jsx";
import ProfessorTabs from "./ProfessorTabs.jsx";

const asList = (value) => Array.isArray(value) ? value : value?.items ?? value?.content ?? [];
const personName = (person) => [person?.prenom ?? person?.firstName, person?.nom ?? person?.lastName].filter(Boolean).join(" ");
const sessionOptions = (date = new Date()) => {
    let year = date.getFullYear();
    const month = date.getMonth() + 1;
    let currentTerm = month <= 4 ? 0 : month <= 8 ? 1 : 2;
    if (currentTerm === 2 && month === 12 && date.getDate() >= 15) {
        year += 1;
        currentTerm = 0;
    }
    currentTerm += 1;
    if (currentTerm === 3) {
        currentTerm = 0;
        year += 1;
    }
    const terms = [{code: "H", label: "Hiver"}, {code: "E", label: "Été"}, {code: "A", label: "Automne"}];
    const options = [];
    const offsets = [0, -1, -2, -3, ...Array.from({length: 12}, (_, index) => index + 1)];
    for (const offset of offsets) {
        const absoluteTerm = year * 3 + currentTerm - offset;
        const sessionYear = Math.floor(absoluteTerm / 3);
        const term = terms[((absoluteTerm % 3) + 3) % 3];
        if (sessionYear >= 2024 && sessionYear <= year) options.push({
            id: `${term.code}${String(sessionYear % 100).padStart(2, "0")}`,
            name: `${term.label} ${sessionYear}`
        });
    }
    return options;
};
const draftKey = (id) => `inseek.professor.environment-evaluation.${id}`;
const isSigned = (student) => [student?.statutRecherche, student?.statutContrat, student?.contractStatus]
    .some((status) => String(status ?? "").toUpperCase().includes("SIGNED") || String(status ?? "").toUpperCase().includes("SIGNE"));
const dateOnly = (value) => value ? String(value).slice(0, 10) : "";
const formatLocalDate = (value) => {
    const [year, month, day] = dateOnly(value).split("-").map(Number);
    return year && month && day ? new Date(year, month - 1, day).toLocaleDateString() : "";
};
const localDateString = (date = new Date()) => [date.getFullYear(), String(date.getMonth() + 1).padStart(2, "0"), String(date.getDate()).padStart(2, "0")].join("-");
const fromPrefill = (prefill) => ({
    student: prefill.studentName ?? "",
    discipline: prefill.discipline ?? "",
    company: prefill.companyName ?? "",
    employer: prefill.supervisorName ?? "",
    offer: prefill.offerTitle ?? "",
    startDate: dateOnly(prefill.contractStartDate),
    endDate: dateOnly(prefill.contractEndDate),
});
const fromSubmittedEvaluation = (evaluation, prefill) => ({
    ...fromPrefill(prefill),
    visitDate: dateOnly(evaluation.visitDate),
    supervision: String(evaluation.supervisionRating ?? ""),
    taskFit: String(evaluation.taskComplianceRating ?? ""),
    workEnvironment: String(evaluation.workEnvironmentRating ?? ""),
    comments: evaluation.evaluationComment ?? "",
    submittedAt: evaluation.evaluationSubmittedAt ?? "",
});
const defaultEvaluation = (student) => ({
    visitDate: "",
    supervision: "",
    taskFit: "",
    workEnvironment: "",
    comments: "",
    student: personName(student),
    discipline: student?.discipline ?? "",
    company: student?.entrepriseAccueil ?? student?.nomEntreprise ?? student?.entreprise ?? "",
    employer: student?.tuteurEntreprise ?? student?.nomEmployeur ?? student?.employeur ?? "",
    offer: student?.titreOffre ?? student?.offreDeStage ?? "",
    startDate: student?.dateDebut ?? student?.dateDebutStage ?? "",
    endDate: student?.dateFin ?? student?.dateFinStage ?? "",
});

function statusLabel(status, t) {
    const normalized = String(status ?? "").toUpperCase();
    const labels = {
        EN_ATTENTE: "professorDashboard.status.pending",
        VALIDE: "professorDashboard.status.approved",
        ACCEPTE: "professorDashboard.status.accepted",
        REJETE: "professorDashboard.status.rejected",
    };
    return normalized ? t(labels[normalized] ?? "professorDashboard.status.unknown", {
        status: normalized,
        defaultValue: normalized
    }) : t("professorDashboard.status.unknown", "Statut inconnu");
}

export default function ProfessorDashboard() {
    const {t} = useTranslation();
    const {pathname} = useLocation();
    const activeTab = pathname.endsWith("/evaluations") ? "evaluations" : "students";
    const [students, setStudents] = useState([]);
    const [sessions] = useState(() => sessionOptions());
    const [selectedSessionId, setSelectedSessionId] = useState(() => sessionOptions()[0]?.id ?? "ALL");
    const [applications, setApplications] = useState({});
    const [evaluationPrefill, setEvaluationPrefill] = useState({});
    const [expandedId, setExpandedId] = useState(null);
    const [loading, setLoading] = useState(true);
    const [loadingApplicationsId, setLoadingApplicationsId] = useState(null);
    const [error, setError] = useState("");
    const [selectedEvaluationId, setSelectedEvaluationId] = useState(null);
    const [submittingEvaluationId, setSubmittingEvaluationId] = useState(null);
    const [submissionError, setSubmissionError] = useState("");
    const evaluationContentRef = useRef(null);
    const [drafts, setDrafts] = useState(() => {
        try {
            return JSON.parse(localStorage.getItem("inseek.professor.environment-evaluation.drafts.v2") || "{}");
        } catch {
            return {};
        }
    });
    const [submitted, setSubmitted] = useState({});
    const [fieldErrors, setFieldErrors] = useState({});
    const [saved, setSaved] = useState(false);

    useEffect(() => localStorage.setItem("inseek.professor.environment-evaluation.drafts.v2", JSON.stringify(drafts)), [drafts]);
    useEffect(() => {
        if (selectedEvaluationId === null) return undefined;
        const closeOnEscape = (event) => {
            if (event.key === "Escape") setSelectedEvaluationId(null);
        };
        document.addEventListener("keydown", closeOnEscape);
        return () => document.removeEventListener("keydown", closeOnEscape);
    }, [selectedEvaluationId]);
    useEffect(() => {
        if (expandedId === null) return undefined;
        const closeOnEscape = (event) => {
            if (event.key === "Escape") setExpandedId(null);
        };
        document.addEventListener("keydown", closeOnEscape);
        return () => document.removeEventListener("keydown", closeOnEscape);
    }, [expandedId]);

    useEffect(() => {
        let active = true;
        if (!selectedSessionId) return undefined;
        setLoading(true);
        setStudents([]);
        setError("");
        api.professor.getStudents(selectedSessionId).then(async (response) => {
            if (!response.ok) throw new Error("load_failed");
            const list = asList(await response.json());
            const evaluations = await Promise.all(list.map(async (student) => {
                const prefillResponse = await api.professor.getEvaluationPrefill(student.id);
                if (!prefillResponse.ok) return null;
                const prefill = await prefillResponse.json();
                const evaluationResponse = await api.professor.getSubmittedEvaluation(student.id);
                if (!evaluationResponse.ok && evaluationResponse.status !== 404) throw new Error("evaluation_load_failed");
                const evaluation = evaluationResponse.ok ? await evaluationResponse.json() : null;
                return {studentId: student.id, prefill, evaluation};
            }));
            if (!active) return;
            setStudents(list);
            setEvaluationPrefill(Object.fromEntries(evaluations.filter(Boolean).map(({
                                                                                         studentId,
                                                                                         prefill
                                                                                     }) => [studentId, prefill])));
            setSubmitted(Object.fromEntries(evaluations.filter(item => item?.evaluation)
                .map(({studentId, prefill, evaluation}) => [studentId, fromSubmittedEvaluation(evaluation, prefill)])));
        }).catch(() => {
            if (active) setError(t("professorDashboard.errors.students", "Impossible de charger la liste de vos étudiants."));
        }).finally(() => {
            if (active) setLoading(false);
        });
        return () => {
            active = false;
        };
    }, [t, selectedSessionId]);

    const toggleApplications = async (student) => {
        if (expandedId === student.id) {
            setExpandedId(null);
            return;
        }
        setExpandedId(student.id);
        if (applications[student.id]) return;
        setLoadingApplicationsId(student.id);
        setError("");
        try {
            const response = await api.professor.getStudentApplications(student.id);
            if (!response.ok) throw new Error("load_failed");
            const data = asList(await response.json());
            setApplications((current) => ({...current, [student.id]: data}));
        } catch {
            setError(t("professorDashboard.errors.applications", "Impossible de charger les demandes de cet étudiant."));
        } finally {
            setLoadingApplicationsId(null);
        }
    };

    const setEvaluationField = (studentId, field, value) => {
        setDrafts((current) => ({...current, [studentId]: {...current[studentId], [field]: value}}));
        setSaved(true);
        setFieldErrors((current) => ({...current, [field]: ""}));
    };
    const openEvaluation = (student) => {
        if (!submitted[student.id] && !drafts[student.id]) {
            setDrafts((current) => ({...current, [student.id]: defaultEvaluation(student)}));
        }
        setSelectedEvaluationId(student.id);
        setSubmissionError("");
        setSaved(false);
        setFieldErrors({});
        if (evaluationPrefill[student.id]) {
            mergeEvaluationPrefill(student.id, fromPrefill(evaluationPrefill[student.id]));
            return;
        }
        api.professor.getEvaluationPrefill(student.id).then(async response => {
            if (!response.ok) throw new Error("prefill_failed");
            const prefill = await response.json();
            setEvaluationPrefill(current => ({...current, [student.id]: prefill}));
            mergeEvaluationPrefill(student.id, fromPrefill(prefill));
        }).catch(() => setError(t("professorDashboard.errors.prefill", "Impossible de charger les renseignements du stage.")));
    };
    const mergeEvaluationPrefill = (studentId, prefill) => {
        setDrafts(current => {
            const existing = current[studentId] ?? {};
            return {
                ...current,
                [studentId]: {...defaultEvaluation(students.find(item => item.id === studentId) ?? {}), ...existing, ...prefill}
            };
        });
    };
    const submitEvaluation = async (student) => {
        setSubmissionError("");
        const storedData = drafts[student.id] ?? defaultEvaluation(student);
        const data = {
            ...storedData,
            supervision: storedData.supervision || "",
            taskFit: storedData.taskFit || "",
            workEnvironment: storedData.workEnvironment || "",
        };
        const nextErrors = {};
        ["visitDate", "supervision", "taskFit", "workEnvironment"].forEach((field) => {
            if (!data[field]) nextErrors[field] = t("professorDashboard.evaluation.required", "Ce champ est obligatoire.");
        });
        const today = localDateString();
        if (data.visitDate && ((data.startDate && data.visitDate < data.startDate)
            || (data.endDate && data.visitDate > data.endDate) || data.visitDate > today)) {
            const earliest = data.startDate || "le début du stage";
            const latest = [data.endDate, today].filter(Boolean).sort()[0];
            nextErrors.visitDate = t(
                "professorDashboard.evaluation.visitDateInvalid",
                `La date de visite doit être comprise entre ${earliest} et ${latest}, et ne peut pas être dans le futur. (Date choisie : ${data.visitDate}.)`
            );
        }
        setFieldErrors(nextErrors);
        if (Object.keys(nextErrors).length) {
            const firstErrorIndex = nextErrors.visitDate ? 0 : ["visitDate", "supervision", "taskFit", "workEnvironment"]
                .findIndex((field) => !data[field]);
            const fields = document.querySelectorAll('[role="dialog"] input[type="date"], [role="dialog"] input[type="range"]');
            fields[firstErrorIndex]?.focus({preventScroll: true});
            setSubmissionError(nextErrors.visitDate || t(
                "professorDashboard.evaluation.completeRequiredFields",
                "Complétez la date de visite et choisissez une note pour chacun des trois critères avant de soumettre."
            ));
            evaluationContentRef.current?.scrollTo({top: 0, behavior: "smooth"});
            return;
        }
        const payload = {
            studentId: Number(student.id),
            visitDate: data.visitDate,
            supervisionRating: Number(data.supervision),
            taskComplianceRating: Number(data.taskFit),
            workEnvironmentRating: Number(data.workEnvironment),
            discipline: evaluationPrefill[student.id]?.discipline ?? student.discipline ?? null,
            evaluationComment: data.comments ?? "",
        };
        try {
            setSubmittingEvaluationId(student.id);
            const response = await api.professor.submitEnvironmentEvaluation(payload);
            if (!response.ok) {
                const detail = (await response.text()).trim();
                throw new Error(detail || `HTTP ${response.status}`);
            }
            const result = await response.json();
            setSubmitted((current) => ({
                ...current,
                [student.id]: fromSubmittedEvaluation(result, evaluationPrefill[student.id])
            }));
            setError("");
            setDrafts((current) => {
                const next = {...current};
                delete next[student.id];
                return next;
            });
            setSelectedEvaluationId(null);
        } catch (cause) {
            const detail = cause instanceof Error ? cause.message : "";
            setSubmissionError(`${t("professorDashboard.errors.submit", "Impossible de soumettre l’évaluation. Vérifiez que le stage est actif et réessayez.")}${detail ? ` (${detail})` : ""}`);
        } finally {
            setSubmittingEvaluationId(null);
        }
    };
    const hasActiveInternship = (student) => Boolean(evaluationPrefill[student.id]);
    const pendingEvaluations = students.filter(student => hasActiveInternship(student) && !submitted[student.id]).length;

    return (
        <section className="flex-1 px-4 py-10 sm:px-6 sm:py-14 lg:px-8">
            <div className="mx-auto w-full max-w-6xl">
                <header>
                    <span
                        className="inline-flex rounded-full bg-pink px-3 py-1 text-xs font-bold uppercase tracking-[0.15em] text-ink">{t("professorDashboard.eyebrow", "Espace professeur")}</span>
                    <h1 className="mt-5 text-3xl font-black tracking-tight text-ink sm:text-4xl">{activeTab === "evaluations" ? t("professorDashboard.evaluation.pageTitle", "Évaluations des milieux") : t("professorDashboard.title", "Mes étudiants")}</h1>
                    <p className="mt-3 max-w-2xl text-sm leading-7 text-ink-soft">{activeTab === "evaluations" ? t("professorDashboard.evaluation.pageDescription", "Évaluez le milieu de stage des étudiants dont le contrat est signé et consultez les évaluations déjà soumises.") : t("professorDashboard.description", "Consultez les étudiants qui vous sont assignés et suivez l’état de leurs demandes de stage.")}</p>
                </header>
                <ProfessorTabs activeTab={activeTab} pendingCount={pendingEvaluations}/>

                {activeTab === "evaluations" &&
                    <section className="mt-7 rounded-[1.5rem] border border-line bg-surface p-5 shadow-sm sm:p-6"
                             aria-label={t("professorDashboard.evaluation.sectionTitle", "Évaluation du milieu de stage")}>
                        <div className="flex flex-wrap items-end justify-between gap-3">
                            <div><p
                                className="text-xs font-bold uppercase tracking-[0.14em] text-ink-soft">{t("professorDashboard.evaluation.eyebrow", "Suivi de stage")}</p>
                                <h2 className="mt-1 text-xl font-black text-ink">{t("professorDashboard.evaluation.sectionTitle", "Évaluation du milieu de stage")}</h2>
                            </div>
                            <span
                                className="rounded-full bg-peach/50 px-3 py-1.5 text-sm font-black text-ink">{pendingEvaluations === 0 ? `0 ${t("professorDashboard.evaluation.remainingZero", "étudiant à évaluer")}` : `${pendingEvaluations} ${t("professorDashboard.evaluation.remaining", "à évaluer")}`}</span>
                        </div>
                        <div className="mt-4 grid gap-3">
                            {students.filter(s => hasActiveInternship(s) || submitted[s.id]).map((student) => {
                                const complete = submitted[student.id];
                                const open = selectedEvaluationId === student.id;
                                const storedData = complete ?? drafts[student.id] ?? defaultEvaluation(student);
                                const data = {
                                    ...storedData,
                                    supervision: storedData.supervision || "",
                                    taskFit: storedData.taskFit || "",
                                    workEnvironment: storedData.workEnvironment || "",
                                };
                                const field = (name, label, type = "textarea", className = "") => {
                                    const required = ["visitDate", "supervision", "taskFit", "workEnvironment"].includes(name);
                                    return <label
                                    className={`block text-sm font-bold text-ink ${className}`} key={name}>
                                    {type === "range" ? <><span
                                        className="flex items-center justify-between gap-3"><span>{label}{required && <>
                                        <span className="text-error" aria-hidden="true">*</span></>}</span><span
                                        className="shrink-0 rounded-full bg-lavender/40 px-3 py-1 text-xs font-black text-ink">{data[name] ? `${Number(data[name])} / 5` : t("professorDashboard.evaluation.ratingChoose", "À choisir")}</span></span><span
                                        className="professor-rating-slider relative mt-0.5 block h-6 w-full cursor-pointer has-[:focus-visible]:rounded-full has-[:focus-visible]:outline has-[:focus-visible]:outline-2 has-[:focus-visible]:outline-offset-2 has-[:focus-visible]:outline-ink disabled:cursor-default">
                                            <span
                                                className="absolute inset-x-2 top-1/2 h-1 -translate-y-1/2 rounded-full bg-lavender/60">
                                                <span
                                                    className="absolute left-0 top-0 h-1 rounded-full bg-ink transition-[width] duration-150 ease-out motion-reduce:transition-none"
                                                    style={{width: `${((Number(data[name] || 1) - 1) / 4) * 100}%`}}/>
                                                <span
                                                    className="absolute top-1/2 z-10 h-4 w-4 -translate-x-1/2 -translate-y-1/2 rounded-full border-2 border-white bg-ink shadow-[0_1px_5px_rgba(48,35,55,0.3)] transition-[left,transform] duration-150 ease-out motion-reduce:transition-none"
                                                    style={{left: `${((Number(data[name] || 1) - 1) / 4) * 100}%`}}/>
                                            </span>
                                            <input type="range" min="1" max="5" step="0.5" disabled={Boolean(complete)}
                                                   value={data[name] || "1"}
                                                   onChange={e => setEvaluationField(student.id, name, e.target.value)}
                                                   aria-label={label}
                                                   className="absolute inset-0 z-20 h-full w-full cursor-pointer opacity-0 disabled:cursor-default"/>
                                        </span><span
                                        className="flex items-center justify-between gap-2 text-[10px] font-bold text-ink-soft"><span
                                        className="rounded-full bg-canvas px-2.5 py-1">{t("professorDashboard.evaluation.ratingLow", "1 · À améliorer")}</span><span
                                        className="rounded-full bg-canvas px-2.5 py-1">{t("professorDashboard.evaluation.ratingHigh", "5 · Excellent")}</span></span></> : <>{label}{type === "date" ?
                                        <>{required && <> <span className="text-error"
                                                                aria-hidden="true">*</span></>}<input type="date"
                                                                                                      disabled={Boolean(complete)}
                                                                                                      value={data[name] || ""}
                                               min={data.startDate || undefined}
                                               max={[data.endDate, localDateString()].filter(Boolean).sort()[0]}
                                               onChange={e => setEvaluationField(student.id, name, e.target.value)}
                                                                                                      className="mt-1.5 w-full rounded-xl border border-line bg-white px-3 py-3 font-normal"/></> :
                                        <textarea rows="4" disabled={Boolean(complete)} value={data[name] || ""}
                                                  onChange={e => setEvaluationField(student.id, name, e.target.value)}
                                                  className="mt-1.5 w-full resize-y rounded-xl border border-line bg-white px-3 py-3 font-normal"/>}</>}
                                    {fieldErrors[name] && !complete && <span
                                        className="mt-1 block text-xs font-semibold text-error">{fieldErrors[name]}</span>}</label>;
                                };
                                return <article key={student.id}
                                                className="overflow-hidden rounded-xl border border-line bg-canvas/50">
                                    <div
                                        className="flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between">
                                        <div><h3
                                            className="font-black">{personName(student) || t("professorDashboard.student", "Étudiant")}</h3>
                                            <p className="mt-1 text-sm text-ink-soft">{student.nomEntreprise ?? student.entreprise ?? t("professorDashboard.evaluation.companyPending", "Entreprise à confirmer")}{student.statutRecherche && ` · ${t(`professorDashboard.studentStatuses.${String(student.statutRecherche).toUpperCase()}`, {defaultValue: student.statutRecherche})}`}</p>
                                        </div>
                                        <button type="button" onClick={() => openEvaluation(student)}
                                                className="rounded-xl bg-ink px-4 py-2.5 text-sm font-bold text-white">{complete ? t("professorDashboard.evaluation.view", "Voir l’évaluation") : t("professorDashboard.evaluation.start", "Évaluer le milieu de stage")}</button>
                                    </div>
                                    {open && <div
                                        className="fixed inset-0 z-[90] flex items-end justify-center overflow-y-auto bg-ink/70 p-0 backdrop-blur-sm sm:items-center sm:p-5"
                                        role="presentation"
                                        onMouseDown={event => event.target === event.currentTarget && setSelectedEvaluationId(null)}>
                                        <section role="dialog" aria-modal="true"
                                                 aria-labelledby="environment-evaluation-title"
                                                 className="flex max-h-[100dvh] w-full max-w-5xl flex-col overflow-hidden rounded-t-[2rem] border border-line bg-canvas shadow-[0_24px_80px_rgba(48,35,55,0.3)] sm:max-h-[calc(100vh-3rem)] sm:rounded-[2rem]">
                                            <header
                                                className="shrink-0 border-b border-line bg-surface px-5 py-5 sm:px-8 sm:py-6">
                                                <div className="flex items-start justify-between gap-4">
                                                    <div className="min-w-0">
                                                        <p className="text-xs font-bold uppercase tracking-[0.15em] text-ink-soft">{t("professorDashboard.evaluation.eyebrow", "Suivi de stage")}</p>
                                                        <h2 id="environment-evaluation-title"
                                                            className="mt-2 text-2xl font-black tracking-tight text-ink sm:text-3xl">{t("professorDashboard.evaluation.sectionTitle", "Évaluation du milieu de stage")}</h2>
                                                    </div>
                                                    <div
                                                        className="flex max-w-[45%] shrink-0 items-center gap-2 sm:max-w-none sm:gap-3">
                                                        <p className="max-w-full truncate rounded-full border border-lavender bg-lavender/35 px-3 py-2 text-right text-xs font-black text-ink sm:text-sm">{personName(student) || t("professorDashboard.student", "Étudiant")}</p>
                                                        <button type="button"
                                                                aria-label={t("professorDashboard.evaluation.closeModal", "Fermer l’évaluation")}
                                                                onClick={() => setSelectedEvaluationId(null)}
                                                                className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-xl border border-line text-ink-soft transition-colors hover:border-ink hover:bg-lavender/30 hover:text-ink focus:outline-none focus:ring-4 focus:ring-pink/40">×
                                                        </button>
                                                    </div>
                                                </div>
                                            </header>
                                            <div ref={evaluationContentRef}
                                                 className="min-h-0 flex-1 overflow-y-auto p-4 sm:p-8">
                                                {submissionError && <p role="alert"
                                                                       className="mb-4 rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm font-semibold text-rose-700">{submissionError}</p>}
                                                <div className="mb-3 flex flex-wrap items-center justify-between gap-3">
                                                    <div className="min-w-0">
                                                        <h3 className="text-lg font-black tracking-tight text-ink">{t("professorDashboard.evaluation.internshipInfo", "Renseignements sur le stage")}</h3>
                                                    </div>
                                                    {complete && <span
                                                        className="rounded-full bg-lavender/40 px-3 py-1.5 text-xs font-black text-ink">{t("professorDashboard.evaluation.submittedStatus", "Soumise")}</span>}
                                                </div>
                                                <section
                                                    className="rounded-2xl border border-line bg-canvas p-3 sm:p-4">
                                                    <dl className="grid gap-3 sm:grid-cols-2 lg:grid-cols-6">
                                                        <div
                                                            className="rounded-xl border border-line bg-surface p-4 lg:col-span-3">
                                                            <dt className="text-xs font-bold uppercase tracking-wide text-ink-soft">{t("professorDashboard.evaluation.company", "Entreprise")}</dt>
                                                            <dd className="mt-1.5 text-base font-black text-ink">{data.company || t("professorDashboard.evaluation.companyPending", "Entreprise à confirmer")}</dd>
                                                        </div>
                                                        <div
                                                            className="rounded-xl border border-line bg-surface p-4 lg:col-span-3">
                                                            <dt className="text-xs font-bold uppercase tracking-wide text-ink-soft">{t("professorDashboard.evaluation.discipline", "Discipline")}</dt>
                                                            <dd className="mt-1.5 text-sm font-semibold text-ink">{data.discipline || student.discipline || "—"}</dd>
                                                        </div>
                                                        <div
                                                            className="rounded-xl border border-line bg-surface p-4 lg:col-span-2">
                                                            <dt className="text-xs font-bold uppercase tracking-wide text-ink-soft">{t("professorDashboard.evaluation.employer", "Superviseur d’entreprise")}</dt>
                                                            <dd className="mt-1.5 text-sm font-semibold text-ink">{data.employer || "—"}</dd>
                                                        </div>
                                                        <div
                                                            className="rounded-xl border border-line bg-surface p-4 lg:col-span-2">
                                                            <dt className="text-xs font-bold uppercase tracking-wide text-ink-soft">{t("professorDashboard.evaluation.offer", "Offre de stage")}</dt>
                                                            <dd className="mt-1.5 text-sm font-semibold text-ink">{data.offer || "—"}</dd>
                                                        </div>
                                                        <div
                                                            className="rounded-xl border border-line bg-surface p-4 sm:col-span-2 lg:col-span-2">
                                                            <dt className="text-xs font-bold uppercase tracking-wide text-ink-soft">{t("professorDashboard.evaluation.period", "Période du stage")}</dt>
                                                            <dd className="mt-1.5 text-sm font-semibold text-ink">{[data.startDate, data.endDate].filter(Boolean).join(" – ") || "—"}</dd>
                                                        </div>
                                                    </dl>
                                                </section>
                                                <section className="mt-6">
                                                    <div className="mb-4"><p
                                                        className="text-xs font-bold uppercase tracking-[0.14em] text-ink-soft">{t("professorDashboard.evaluation.reviewSection", "Visite et appréciation")}</p>
                                                        <h3 className="mt-1 text-xl font-black text-ink">{t("professorDashboard.evaluation.reviewTitle", "Évaluation du milieu")}</h3>
                                                    </div>
                                                    <div
                                                        className="grid gap-4">{field("visitDate", t("professorDashboard.evaluation.visitDate", "Date de visite"), "date")}
                                                        <div
                                                            className="rounded-2xl border border-line bg-white px-4 sm:px-5">
                                                            <div
                                                                className="divide-y divide-line">{field("supervision", t("professorDashboard.evaluation.supervision", "Qualité de l’encadrement"), "range", "py-2.5")}{field("taskFit", t("professorDashboard.evaluation.taskFit", "Conformité des tâches avec l’offre"), "range", "py-2.5")}{field("workEnvironment", t("professorDashboard.evaluation.workEnvironment", "Conditions et environnement de travail"), "range", "py-2.5")}</div>
                                                        </div>
                                                        {field("comments", t("professorDashboard.evaluation.comments", "Commentaires généraux"), "textarea")}
                                                    </div>
                                                </section>
                                                {complete &&
                                                    <p className="mt-6 rounded-xl border border-lavender bg-lavender/20 p-4 text-sm font-bold text-ink">{t("professorDashboard.evaluation.submitted", "Soumise le")} {formatLocalDate(complete.submittedAt)}</p>}
                                            </div>
                                            {!complete && <footer
                                                className="sticky bottom-0 flex shrink-0 flex-col gap-3 border-t border-line bg-surface px-5 py-4 sm:flex-row sm:items-center sm:justify-between sm:px-8">
                                                <div><p
                                                    className="text-xs font-bold text-ink-soft">{saved ? t("professorDashboard.evaluation.saved", "Brouillon sauvegardé sur cet appareil") : t("professorDashboard.evaluation.autoSave", "Le brouillon est sauvegardé automatiquement.")}</p>
                                                </div>
                                                <button type="button" onClick={() => submitEvaluation(student)}
                                                        disabled={submittingEvaluationId === student.id}
                                                        className="rounded-xl bg-ink px-6 py-3 text-sm font-bold text-white transition hover:bg-ink-soft disabled:cursor-wait disabled:opacity-60">{submittingEvaluationId === student.id ? t("professorDashboard.evaluation.submitting", "Envoi en cours…") : t("professorDashboard.evaluation.submit", "Soumettre l’évaluation")}</button>
                                            </footer>}
                                        </section>
                                    </div>}
                                </article>;
                            })}
                            {!students.some(s => hasActiveInternship(s) || submitted[s.id]) &&
                                <p className="rounded-xl bg-canvas p-4 text-sm text-ink-soft">{t("professorDashboard.evaluation.none", "Aucun étudiant avec un contrat signé à évaluer pour le moment.")}</p>}
                        </div>
                    </section>}

                {error &&
                    <p className="mt-6 rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm font-semibold text-rose-700"
                       role="alert">{error}</p>}
                {activeTab === "students" && <section
                    className="mt-8 rounded-[1.5rem] border border-line bg-surface p-5 shadow-sm sm:flex sm:items-end sm:justify-between sm:gap-6 sm:p-6">
                    <div>
                        <p className="text-xs font-bold uppercase tracking-[0.14em] text-ink-soft">{t("professorDashboard.sessionEyebrow", "Suivi par session")}</p>
                        <h2 className="mt-1 text-lg font-black text-ink">{t("professorDashboard.sessionTitle", "Session du Cégep")}</h2>
                    </div>
                    <label className="mt-4 block w-fit sm:mt-0">
                        <span className="sr-only">{t("professorDashboard.session", "Sélectionner une session")}</span>
                        <DropdownSelect value={selectedSessionId}
                                        onChange={event => setSelectedSessionId(event.target.value)}
                                        wrapperClassName="w-fit"
                                        className="field-sizing-content w-fit rounded-xl border border-line bg-canvas px-4 py-3 text-sm font-semibold text-ink outline-none focus:border-lavender">
                            <option value="ALL">{t("professorDashboard.allSessions", "Toutes les sessions")}</option>
                            {sessions.map(session => <option key={session.id}
                                                             value={session.id}>{session.name}</option>)}
                        </DropdownSelect>
                    </label>
                </section>}

                {activeTab === "students" && (loading ?
                    <p className="py-14 text-center text-sm font-medium text-ink-soft">{t("professorDashboard.loading", "Chargement de vos étudiants…")}</p> : students.length === 0 ? (
                        <div className="mt-8 rounded-[1.75rem] border border-line bg-surface p-8 text-center shadow-sm">
                            <h2 className="text-lg font-black text-ink">{t("professorDashboard.emptyTitle", "Aucun étudiant assigné")}</h2>
                            <p className="mt-2 text-sm leading-6 text-ink-soft">{t("professorDashboard.emptyDescription", "Aucun étudiant n’est assigné à cette sélection.")}</p>
                        </div>
                    ) : (
                        <div className="mt-8 grid gap-4">
                            {students.map((student) => {
                                const isExpanded = expandedId === student.id;
                                const requests = applications[student.id];
                                return <article key={student.id}
                                                className="overflow-hidden rounded-[1.5rem] border border-line bg-surface shadow-sm">
                                    <div
                                        className="grid grid-cols-1 gap-3 p-3 lg:grid-cols-[minmax(0,1fr)_auto] lg:items-start lg:gap-4 lg:p-4 xl:grid-cols-[1.1fr_1.3fr_1fr_1fr_1fr_auto] xl:items-center">
                                        <div className="min-w-0">
                                            <h2 className="text-base font-black text-ink">
                                                <button type="button" onClick={() => toggleApplications(student)}
                                                        className="text-left underline decoration-lavender decoration-2 underline-offset-4 hover:text-ink-soft">{personName(student) || t("professorDashboard.student", "Étudiant")}</button>
                                            </h2>
                                            <p className="mt-0.5 truncate text-xs text-ink-soft">{student.email ?? student.courriel ?? "—"}</p>
                                        </div>
                                        <div className="flex flex-wrap gap-1.5 lg:col-span-2 xl:col-span-1">
                                            {student.discipline && <span
                                                className="rounded-full bg-lavender/35 px-2.5 py-0.5 text-[11px] font-bold text-ink">{t("professorDashboard.discipline", "Discipline")} : {t(`employerOffers.disciplines.${String(student.discipline).toUpperCase()}`, {defaultValue: student.discipline})}</span>}
                                            {student.statutRecherche && <span
                                                className="rounded-full bg-canvas px-2.5 py-0.5 text-[11px] font-bold text-ink-soft">{t("professorDashboard.searchStatus", "Recherche")}: {t(`professorDashboard.studentStatuses.${String(student.statutRecherche).toUpperCase()}`, {defaultValue: t("professorDashboard.status.unknown", "Statut inconnu")})}</span>}
                                        </div>
                                        <dl className="grid grid-cols-1 gap-y-2 text-xs sm:grid-cols-2 sm:gap-x-4 lg:col-span-2 lg:grid-cols-3 xl:contents">
                                            <div
                                                className="flex min-w-0 items-baseline justify-between gap-3 sm:block xl:block">
                                                <dt className="shrink-0 text-[10px] font-bold uppercase tracking-wide text-ink-soft">{t("professorDashboard.company", "Entreprise")}</dt>
                                                <dd className="min-w-0 break-words text-right font-semibold text-ink sm:text-left xl:truncate">{student.entrepriseAccueil ?? student.nomEntreprise ?? student.entreprise ?? student.companyName ?? "—"}</dd>
                                            </div>
                                            <div
                                                className="flex min-w-0 items-baseline justify-between gap-3 sm:block xl:block">
                                                <dt className="shrink-0 text-[10px] font-bold uppercase tracking-wide text-ink-soft">{t("professorDashboard.companyTutor", "Tuteur en entreprise")}</dt>
                                                <dd className="min-w-0 break-words text-right font-semibold text-ink sm:text-left xl:truncate">{student.tuteurEntreprise ?? student.nomEmployeur ?? student.employeur ?? "—"}</dd>
                                            </div>
                                            <div
                                                className="flex min-w-0 items-baseline justify-between gap-3 sm:block xl:block">
                                                <dt className="shrink-0 text-[10px] font-bold uppercase tracking-wide text-ink-soft">{t("professorDashboard.internshipStatus", "Statut du stage")}</dt>
                                                <dd className="min-w-0 break-words text-right font-semibold text-ink sm:text-left xl:truncate">{student.statutRecherche ? t(`professorDashboard.studentStatuses.${String(student.statutRecherche).toUpperCase()}`, {defaultValue: student.statutRecherche}) : "—"}</dd>
                                            </div>
                                        </dl>
                                        <button type="button" aria-expanded={isExpanded}
                                                onClick={() => toggleApplications(student)}
                                                className="w-full rounded-lg bg-ink px-4 py-3 text-center text-xs font-bold text-white transition hover:bg-ink-soft lg:col-start-2 lg:row-start-1 lg:w-auto lg:justify-self-end lg:py-2.5 xl:col-start-auto xl:row-start-auto">
                                            {isExpanded ? t("professorDashboard.hideApplications", "Masquer les demandes") : t("professorDashboard.viewApplications", "Voir les demandes")}
                                        </button>
                                    </div>
                                    {isExpanded && <div
                                        className="fixed inset-0 z-[85] flex items-end justify-center bg-ink/70 p-0 backdrop-blur-sm sm:items-center sm:p-6"
                                        role="presentation"
                                        onMouseDown={event => event.target === event.currentTarget && setExpandedId(null)}>
                                        <section
                                            className="flex max-h-[100dvh] w-full max-w-3xl flex-col overflow-hidden rounded-t-[2rem] border border-line bg-surface shadow-[0_24px_80px_rgba(48,35,55,0.3)] sm:max-h-[calc(100vh-3rem)] sm:rounded-[2rem]"
                                            role="dialog" aria-modal="true"
                                            aria-labelledby="professor-applications-title">
                                            <header
                                                className="flex shrink-0 items-start justify-between gap-4 border-b border-line bg-surface px-5 py-5 sm:px-7">
                                                <div className="min-w-0"><p
                                                    className="text-xs font-bold uppercase tracking-[0.15em] text-ink-soft">{t("professorDashboard.eyebrow", "Espace professeur")}</p>
                                                    <h2 id="professor-applications-title"
                                                        className="mt-1 text-2xl font-black tracking-tight text-ink">{t("professorDashboard.applicationsTitle", "Demandes de stage")}</h2>
                                                    <p className="mt-1 text-sm font-semibold text-ink-soft">{personName(student) || t("professorDashboard.student", "Étudiant")}</p>
                                                </div>
                                                <button type="button" onClick={() => setExpandedId(null)}
                                                        aria-label={t("professorDashboard.applicationsClose", "Fermer les demandes")}
                                                        className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-xl border border-line text-ink-soft transition-colors hover:border-ink hover:bg-lavender/30 hover:text-ink focus:outline-none focus:ring-4 focus:ring-pink/40">×
                                                </button>
                                            </header>
                                            <div className="min-h-0 flex-1 overflow-y-auto bg-canvas p-4 sm:p-6">
                                                {loadingApplicationsId === student.id ?
                                                    <p className="rounded-xl border border-line bg-surface p-5 text-sm text-ink-soft">{t("professorDashboard.loadingApplications", "Chargement des demandes…")}</p> : error ?
                                                        <p role="alert"
                                                           className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm font-semibold text-rose-700">{error}</p> : requests?.length ?
                                                            <div className="grid gap-3">{requests.map(application => {
                                                                const offer = application.offreDeStageDTO ?? {};
                                                                return <article key={application.id}
                                                                                className="flex flex-col gap-3 rounded-2xl border border-line bg-surface p-4 sm:flex-row sm:items-center sm:justify-between sm:p-5">
                                                                    <div className="min-w-0"><p
                                                                        className="font-black text-ink">{offer.position || offer.nomEntreprise || t("professorDashboard.application", "Demande de stage")}</p>{offer.nomEntreprise &&
                                                                        <p className="mt-1 text-sm font-semibold text-ink-soft">{offer.nomEntreprise}</p>}
                                                                        <p className="mt-2 text-xs text-ink-soft">{t("professorDashboard.appliedOn", "Date de la demande")}: {application.dateApplique || "—"}</p>
                                                                    </div>
                                                                    <span
                                                                        className="inline-flex w-fit shrink-0 rounded-full bg-lavender/35 px-3 py-1.5 text-xs font-black text-ink">{statusLabel(application.statutValidation, t)}</span>
                                                                </article>;
                                                            })}</div> :
                                                            <p className="rounded-xl border border-line bg-surface p-5 text-sm text-ink-soft">{t("professorDashboard.noApplications", "Aucune demande de stage pour cet étudiant.")}</p>}
                                            </div>
                                        </section>
                                    </div>}
                                </article>;
                            })}
                        </div>
                    ))}
            </div>
        </section>
    );
}
