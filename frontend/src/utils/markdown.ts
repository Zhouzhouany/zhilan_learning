function escapeHtml(input: string): string {
  return input
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

/**
 * 轻量 Markdown 渲染：先转义全部 HTML，再按块级/行内规则输出安全标签。
 * 支持标题、段落、有序/无序列表、引用、分割线、行内代码、加粗与代码块。
 */
export function renderMarkdown(source?: string | null): string {
  if (!source) return ''
  const lines = String(source).replace(/\r\n/g, '\n').split('\n')
  let html = ''
  let inCode = false
  let codeLang = ''
  let codeLines: string[] = []
  let listType: 'ul' | 'ol' | null = null

  const inline = (text: string) =>
    escapeHtml(text)
      .replace(/`([^`]+)`/g, '<code>$1</code>')
      .replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')

  const closeList = () => {
    if (listType) {
      html += `</${listType}>`
      listType = null
    }
  }

  for (const raw of lines) {
    const fence = raw.trim()
    if (fence.startsWith('```')) {
      if (!inCode) {
        closeList()
        inCode = true
        codeLang = fence.slice(3).trim()
        codeLines = []
      } else {
        const langBar = codeLang ? `<div class="md-code-bar"><span>${escapeHtml(codeLang)}</span></div>` : ''
        html += `<div class="md-code">${langBar}<pre><code>${escapeHtml(codeLines.join('\n'))}</code></pre></div>`
        inCode = false
        codeLang = ''
      }
      continue
    }
    if (inCode) {
      codeLines.push(raw)
      continue
    }
    const line = raw.trimEnd()
    const trimmed = line.trim()
    if (!trimmed) {
      closeList()
      continue
    }
    const heading = trimmed.match(/^(#{1,4})\s+(.*)$/)
    if (heading) {
      closeList()
      const level = Math.min(4, heading[1].length + 1)
      html += `<h${level}>${inline(heading[2])}</h${level}>`
      continue
    }
    if (/^[-*_]{3,}$/.test(trimmed)) {
      closeList()
      html += '<hr/>'
      continue
    }
    const quote = trimmed.match(/^>\s?(.*)$/)
    if (quote) {
      closeList()
      html += `<blockquote>${inline(quote[1])}</blockquote>`
      continue
    }
    const ul = trimmed.match(/^[-*•]\s+(.*)$/)
    if (ul) {
      if (listType !== 'ul') {
        closeList()
        html += '<ul>'
        listType = 'ul'
      }
      html += `<li>${inline(ul[1])}</li>`
      continue
    }
    const ol = trimmed.match(/^(\d+)[.、)]\s*(.*)$/)
    if (ol) {
      if (listType !== 'ol') {
        closeList()
        html += '<ol>'
        listType = 'ol'
      }
      html += `<li>${inline(ol[2])}</li>`
      continue
    }
    closeList()
    html += `<p>${inline(trimmed)}</p>`
  }

  if (inCode) {
    html += `<div class="md-code"><pre><code>${escapeHtml(codeLines.join('\n'))}</code></pre></div>`
  }
  closeList()
  return html
}