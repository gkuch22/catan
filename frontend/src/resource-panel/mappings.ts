import type {Resource} from "../board/types.ts";

import woodCard from "../assets/resource-cards/wood-card.png";
import stoneCard from "../assets/resource-cards/stone-card.png";
import brickCard from "../assets/resource-cards/brick-card.png";
import wheatCard from "../assets/resource-cards/wheat-card.png";
import sheepCard from "../assets/resource-cards/sheep-card.png";

export const resourceToResourceCardImage = new Map<Resource, string>([
  ["WOOD", woodCard],
  ["STONE", stoneCard],
  ["BRICK", brickCard],
  ["WHEAT", wheatCard],
  ["SHEEP", sheepCard]
]);

