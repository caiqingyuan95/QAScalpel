const { parse } = require('@vue/compiler-sfc');
const fs = require('fs');
const glob = require('fast-glob');
const { extractRelevant } = require('../utils/extractRelevant');

async function findSlice(projectPath, keyword) {
    // Windows 路径兼容：fast-glob 需要正斜杠
    const normalizedPath = projectPath.replace(/\\/g, '/');
    const pattern = `${normalizedPath}/src/**/*.vue`;

    const files = await glob(pattern);

    for (const file of files) {
        const content = fs.readFileSync(file, 'utf-8');
        if (content.includes(keyword)) {
            const { descriptor } = parse(content);

            return {
                file: file,
                templateSlice: extractRelevant(descriptor.template?.content, keyword),
                scriptSlice: descriptor.scriptSetup?.content || descriptor.script?.content || ''
            };
        }
    }

    return null;
}

module.exports = { findSlice };
