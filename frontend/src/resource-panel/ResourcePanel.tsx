import type {Client} from "@stomp/stompjs";
import type {Resource} from "../board/types.ts";
import "./ResourcePanel.css";
import {useResources} from "../hooks.ts";
import {resourceToResourceCardImage} from "../board/mappings.ts";


interface ResourcePanelProps {
  client: Client | null;
}

export default function ResourcePanel({ client }: ResourcePanelProps) {
  const resources = useResources(client);

  const filteredResources: [string, number][] = [];

  for (const [resource, count] of Object.entries(resources)) {
    if (count > 0) filteredResources.push([resource, count]);
  }

  if (filteredResources.length === 0) return null;

  return (
      <div className="resource-panel">
        {filteredResources.map(([resource, count]) => (
            <div key={resource} className="resource-slot">
              <img
                  src={resourceToResourceCardImage.get(resource as Resource)}
                  alt={resource}
                  className="resource-image"
              />

              <span className="resource-count">
                {count}
              </span>
            </div>
        ))}
      </div>
  );

}
