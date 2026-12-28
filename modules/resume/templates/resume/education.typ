#import "templates.typ": (section-header, theme, education, DEVELOPER_TAG, education-entry, is-html)

#let filtered-edu = education.filter(edu => edu.tags.contains(DEVELOPER_TAG) or edu.tags.contains("ALL"))

#if filtered-edu.len() > 0 {
  section-header("Education")
  if is-html {
    html.elem("ul")[
      #for e in filtered-edu {
        html.elem("li")[#strong[#e.institution] — #e.studyType in #e.area (#e.score, #e.date)]
      }
    ]
  } else {
    grid(
      columns: (1fr, 1fr),
      column-gutter: theme.spacing.large,
      row-gutter: theme.spacing.small,
      ..filtered-edu.map(e => education-entry(
        institution: e.institution,
        degree: e.studyType,
        area: e.area,
        status: e.score,
        date: e.date,
        location: e.studyType,
      ))
    )
  }
}
