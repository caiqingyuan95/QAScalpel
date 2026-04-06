function extractRelevant(content, keyword) {
    if (!content) return '';
    const lines = content.split('\n');
    const idx = lines.findIndex(l => l.includes(keyword));
    if (idx === -1) return '';
    // 截取目标行上下各 10 行上下文
    return lines.slice(Math.max(0, idx - 10), idx + 10).join('\n');
}

module.exports = { extractRelevant };
