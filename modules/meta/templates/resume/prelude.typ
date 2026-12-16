#let is-html = sys.inputs.at("format", default: "pdf") == "html"
#let data-path = "/" + sys.inputs.at("data", default: "assets/pdfs/developer/v1.6/developer.yaml")
#let data = yaml(data-path)

#let STANDARD_GUTTER = 10pt
#let DEVELOPER_TAG = data.at("tag", default: "DEVELOPER")

#let metadata = data.metadata
#let contact = data.contact
#let goals = data.at("goals", default: ())

// Data-first bindings
#let developer = (metadata: metadata)
#let arepo = (
  metadata: (metadata: contact),
  profiles: (profile: data.at("profiles", default: ())),
  certiications: (certification: data.at("certifications", default: ())),
  education: (education: data.at("education", default: ())),
  experiences: (experience: data.at("experiences", default: ())),
  languages: (language: data.at("languages", default: ())),
  projects: (project: data.at("projects", default: ())),
  skills: (skills: data.at("skills", default: ())),
  poems: data.at("poems", default: ()),
  writings: data.at("writings", default: ()),
  scores: data.at("scores", default: ()),
)

#let raw-theme = data.at("theme", default: (:))
#let theme = (
  margin: (top: 0.28in, bottom: 0.28in, left: 0.38in, right: 0.38in),
  font-primary: raw-theme.at("font", default: (:)).at("primary", default: "Libre Baskerville"),
  font-secondary: raw-theme.at("font", default: (:)).at("secondary", default: "Libre Baskerville"),
  font-tertiary: raw-theme.at("font", default: (:)).at("tertiary", default: "Libre Baskerville"),
  font-size: 7.9pt,
  heading-size: 8.8pt,
  name-size: 16.5pt,
  accent-color: rgb(raw-theme.at("color", default: (:)).at("accent", default: "#f5e6a3")),
  text-color: rgb(raw-theme.at("color", default: (:)).at("text", default: "#111827")),
  muted-color: rgb("#4b5563"),
  link-color: rgb(raw-theme.at("color", default: (:)).at("link", default: "#c81d4e")),
  divider-color: rgb(raw-theme.at("color", default: (:)).at("divider", default: "#d1d5db")),
  surface-color: rgb("#f8f9fa"),
  spacing: (
    huge: 12pt,
    large: 9.5pt,
    medium: 6pt,
    small: 4.5pt,
    tiny: 3pt,
  ),
)

#let experience = arepo.experiences.experience
#let projects = arepo.projects.project
#let skills = arepo.skills.skills
#let education = arepo.education.education
#let certifications = arepo.certiications.certification
#let languages = arepo.languages.language
#let profiles = arepo.profiles.profile
#let poems = arepo.poems
#let writings = arepo.writings
#let scores = arepo.scores
