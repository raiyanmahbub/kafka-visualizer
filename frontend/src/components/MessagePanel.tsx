import type { MessageSample } from "../types";

type Props = {
  samples: MessageSample[];
  selectedTopic: string | null;
  showSamples: boolean;
};

export function MessagePanel({ samples, selectedTopic, showSamples }: Props) {
  return (
    <section className="message-card">
      <div className="panel-header">
        <h2>Recent Samples</h2>
        <p>{selectedTopic ? `Showing ${selectedTopic}` : "Select a topic to focus message previews."}</p>
      </div>
      {!showSamples ? (
        <p className="empty-state">Sample previews are hidden.</p>
      ) : samples.length === 0 ? (
        <p className="empty-state">No samples received yet.</p>
      ) : (
        <div className="message-list">
          {samples.map((sample) => (
            <article key={`${sample.topic}-${sample.partition}-${sample.offset}`} className="message-item">
              <header>
                <strong>{sample.topic}</strong>
                <span>P{sample.partition}</span>
                <span>offset {sample.offset}</span>
              </header>
              <dl>
                <div><dt>Key</dt><dd>{sample.key ?? "null"}</dd></div>
                <div><dt>Time</dt><dd>{new Date(sample.timestamp).toLocaleTimeString()}</dd></div>
                <div><dt>Size</dt><dd>{sample.sizeBytes} B</dd></div>
              </dl>
              <pre>{sample.payloadPreview}</pre>
            </article>
          ))}
        </div>
      )}
    </section>
  );
}

