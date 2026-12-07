import { useState } from 'react';
import type { IssueSeverity, PlatformScope, ValidationReport } from '../types/studio';

interface ParityMatrixViewProps {
  report: ValidationReport;
  onJumpToFile: (path: string, targetMode?: 'grid' | 'bedrock' | 'webhooks') => void;
}

export function ParityMatrixView({ report, onJumpToFile }: ParityMatrixViewProps) {
  const [platformFilter, setPlatformFilter] = useState<'all' | PlatformScope>('all');
  const [severityFilter, setSeverityFilter] = useState<'all' | IssueSeverity>('all');

  const filteredIssues = report.issues.filter((issue) => {
    if (platformFilter !== 'all' && issue.platform !== platformFilter) return false;
    if (severityFilter !== 'all' && issue.severity !== severityFilter) return false;
    return true;
  });

  return (
    <div className="parity-layout">
      <section className="workbench-panel" aria-label="Java and Bedrock menu parity matrix">
        <div className="panel-head">
          <div>
            <h2>Java &lt;-&gt; Bedrock Parity Matrix</h2>
            <p className="panel-meta">
              Verifies <span className="mono">ItemsLoader.validateMenu()</span> slot bounds,{' '}
              <span className="mono">bedrock_menu</span> linkage, auto-conversion safety, and webhook targets
            </p>
          </div>
        </div>

        <div className="table-scroll">
          <table className="data-table">
            <thead>
              <tr>
                <th>Java menu</th>
                <th>Java status</th>
                <th>Bedrock strategy</th>
                <th>Bedrock counterpart</th>
                <th>Bedrock status</th>
                <th>Issues</th>
              </tr>
            </thead>
            <tbody>
              {report.parity.map((row) => (
                <tr key={row.javaFile}>
                  <td>
                    <button
                      type="button"
                      className="link-btn mono"
                      onClick={() => onJumpToFile(row.javaFile, 'grid')}
                    >
                      {row.javaFile}
                    </button>
                  </td>
                  <td>
                    <span className={`chip ${row.javaReady ? 'chip--ok' : 'chip--bad'}`}>
                      {row.javaReady ? 'Valid' : 'Blocked'}
                    </span>
                  </td>
                  <td className="mono">{row.bedrockMode}</td>
                  <td>
                    {row.bedrockFile ? (
                      <button
                        type="button"
                        className="link-btn mono"
                        onClick={() => onJumpToFile(row.bedrockFile!, 'bedrock')}
                      >
                        {row.bedrockFile}
                      </button>
                    ) : (
                      <span className="panel-meta">
                        {row.bedrockMode === 'auto-converted' ? 'Runtime SimpleForm' : 'Missing target'}
                      </span>
                    )}
                  </td>
                  <td>
                    <span className={`chip ${row.bedrockReady ? 'chip--ok' : 'chip--bad'}`}>
                      {row.bedrockReady ? 'Ready' : 'Action needed'}
                    </span>
                  </td>
                  <td className="num mono">
                    {row.errors} err / {row.warnings} warn
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="workbench-panel" aria-label="Cross-platform diagnostics ledger">
        <div className="panel-head">
          <div>
            <h2>Cross-Platform Diagnostics Ledger</h2>
            <p className="panel-meta">
              Showing <span className="mono">{filteredIssues.length}</span> of{' '}
              <span className="mono">{report.issues.length}</span> checks
            </p>
          </div>

          <div className="panel-actions">
            <label htmlFor="diag-platform" className="visually-hidden">
              Filter diagnostics by platform
            </label>
            <select
              id="diag-platform"
              className="select"
              value={platformFilter}
              onChange={(e) => setPlatformFilter(e.target.value as 'all' | PlatformScope)}
            >
              <option value="all">All platforms</option>
              <option value="java">Java only</option>
              <option value="bedrock">Bedrock only</option>
              <option value="both">Cross-platform</option>
              <option value="webhook">Webhooks</option>
            </select>

            <label htmlFor="diag-severity" className="visually-hidden">
              Filter diagnostics by severity
            </label>
            <select
              id="diag-severity"
              className="select"
              value={severityFilter}
              onChange={(e) => setSeverityFilter(e.target.value as 'all' | IssueSeverity)}
            >
              <option value="all">All severities</option>
              <option value="error">Errors only</option>
              <option value="warning">Warnings only</option>
              <option value="info">Info notes</option>
            </select>
          </div>
        </div>

        {filteredIssues.length === 0 ? (
          <div className="empty-state">
            <p className="empty-state__title">No issues match the current filters</p>
            <p className="panel-meta">
              All checked Java menus, Bedrock Cumulus forms, action links, and webhooks look consistent.
            </p>
          </div>
        ) : (
          <ul className="diag-list">
            {filteredIssues.map((issue) => (
              <li key={issue.id} className={`diag-row diag-row--${issue.severity}`}>
                <div className="diag-row__top">
                  <span className={`chip chip--${issue.severity === 'error' ? 'bad' : issue.severity === 'warning' ? 'accent' : 'cool'}`}>
                    {issue.severity}
                  </span>
                  <span className="chip mono">{issue.platform}</span>
                  <button
                    type="button"
                    className="link-btn mono"
                    onClick={() =>
                      onJumpToFile(
                        issue.filePath,
                        issue.filePath.startsWith('webhooks/')
                          ? 'webhooks'
                          : issue.filePath.includes('bedrock')
                            ? 'bedrock'
                            : 'grid'
                      )
                    }
                  >
                    {issue.filePath}
                  </button>
                  <span className="mono panel-meta">{issue.subject}</span>
                </div>
                <p className="diag-row__msg">{issue.message}</p>
                <p className="panel-meta">Fix: {issue.fixHint}</p>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}
