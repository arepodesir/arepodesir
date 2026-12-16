#import "templates.typ": (section-header, theme, writings, writing-entry, is-html)

#if writings.len() > 0 {
  section-header("Writings")
  if is-html {
    html.elem("ul")[
      #for w in writings {
        let href = w.at("url", default: none)
        html.elem("li")[
          #if href != none { strong[#link(href)[#w.title]] } else { strong[#w.title] }
          — #w.kind (#w.publication, #w.date)
          #par[#w.summary]
        ]
      }
    ]
  } else {
    grid(
      columns: (1fr, 1fr),
      column-gutter: theme.spacing.large,
      row-gutter: theme.spacing.small,
      ..writings.map(w => writing-entry(
        title: w.title,
        kind: w.kind,
        date: w.date,
        publication: w.publication,
        summary: w.summary,
        url: w.at("url", default: none),
      ))
    )
  }
}
