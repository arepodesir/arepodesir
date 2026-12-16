#import "templates.typ": (developer, section-header, theme)

#section-header("Summary")
#block(width: 100%, breakable: false)[
  #set text(font: theme.font-secondary, size: 7pt, number-width: "tabular")
  #set par(leading: 0.78em)
  #align(center)[#developer.metadata.description]
]
