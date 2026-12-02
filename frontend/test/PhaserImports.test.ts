import { describe, expect, it } from 'vitest';
import ts from 'typescript';

const SOURCES = import.meta.glob<string>('/src/**/*.ts', { query: '?raw', import: 'default', eager: true });
const PHASER_IDENTIFIER = 'Phaser';
const PHASER_MODULE = 'phaser';
/** Far fewer than the sources of the application, so a glob that matches nothing is noticed. */
const MIN_SOURCE_FILES = 100;

function usesPhaserAsValue(file: ts.SourceFile): boolean {
    let used = false;

    const visit = (node: ts.Node): void => {
        const isValueAccess = ts.isPropertyAccessExpression(node) && ts.isIdentifier(node.expression);
        used = used || (isValueAccess && node.expression.getText(file) === PHASER_IDENTIFIER);
        ts.forEachChild(node, visit);
    };
    visit(file);

    return used;
}

function importsPhaser(file: ts.SourceFile): boolean {
    return file.statements.some((statement) => {
        const isPhaserImport = ts.isImportDeclaration(statement) && ts.isStringLiteral(statement.moduleSpecifier);
        const importsValue = isPhaserImport && !statement.importClause?.isTypeOnly && statement.importClause?.name !== undefined;

        return importsValue && (statement.moduleSpecifier as ts.StringLiteral).text === PHASER_MODULE;
    });
}

describe('Phaser imports', () => {
    // docs/guides/phaser4-troubleshooting.md
    it('has an import in every file that uses Phaser as a value', () => {
        const offenders = Object.entries(SOURCES)
            .map(([path, source]) => ({ path, file: ts.createSourceFile(path, source, ts.ScriptTarget.Latest) }))
            .filter(({ file }) => usesPhaserAsValue(file) && !importsPhaser(file))
            .map(({ path }) => path);

        expect(offenders).toEqual([]);
    });

    it('reads the sources of the application', () => {
        expect(Object.keys(SOURCES).length).toBeGreaterThan(MIN_SOURCE_FILES);
    });
});
