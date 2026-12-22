#import "templates.typ": (section-header, theme, scores, score-entry, is-html)

#if scores.len() > 0 {
  section-header("Scores")
  if is-html {
    html.elem("ul")[
      #for s in scores {
        html.elem("li")[
          #strong[#link(s.url)[#s.title]] — #s.key, #s.voicing (#s.year): #s.note
        ]
      }
    ]
  } else {
    grid(
      columns: (1fr, 1fr, 1fr),
      column-gutter: theme.spacing.medium,
      row-gutter: theme.spacing.tiny,
      ..scores.map(s => score-entry(
        title: s.title,
        key-sig: s.key,
        voicing: s.voicing,
        year: s.year,
        note: s.note,
        url: s.at("url", default: none),
      ))
    )
  }
}
