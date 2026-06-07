import type {Color, PortConfig, PortType, Resource} from "./types.ts";

import woodHex from "../assets/hexes/wood-hex.png";
import stoneHex from "../assets/hexes/stone-hex.png";
import brickHex from "../assets/hexes/brick-hex.png";
import wheatHex from "../assets/hexes/wheat-hex.png";
import sheepHex from "../assets/hexes/sheep-hex.png";
import desertHex from "../assets/hexes/desert-hex.png";

import houseSmallRed from "../assets/house/small/house-small-red.png";
import houseSmallGreen from "../assets/house/small/house-small-green.png";
import houseSmallBlue from "../assets/house/small/house-small-blue.png";
import houseSmallYellow from "../assets/house/small/house-small-yellow.png";

import houseBigRed from '../assets/house/big/house-big-red.png';
import houseBigGreen from '../assets/house/big/house-big-green.png';
import houseBigBlue from '../assets/house/big/house-big-blue.png';
import houseBigYellow from '../assets/house/big/house-big-yellow.png';

import roadRed from "../assets/roads/road_red.svg";
import roadGreen from "../assets/roads/road_green.svg";
import roadBlue from "../assets/roads/road_blue.svg";
import roadYellow from "../assets/roads/road_yellow.svg";

import woodShip from "../assets/port/wood-ship.png";
import stoneShip from "../assets/port/stone-ship.png";
import brickShip from "../assets/port/brick-ship.png";
import wheatShip from "../assets/port/wheat-ship.png";
import sheepShip from "../assets/port/sheep-ship.png";
import threeShip from "../assets/port/three-ship.png";
import woodCard from "../assets/resource-cards/wood-card.png";
import stoneCard from "../assets/resource-cards/stone-card.png";
import brickCard from "../assets/resource-cards/brick-card.png";
import wheatCard from "../assets/resource-cards/wheat-card.png";
import sheepCard from "../assets/resource-cards/sheep-card.png";


export const resourceToImage = new Map<Resource, string>([
  ["WOOD", woodHex],
  ["STONE", stoneHex],
  ["BRICK", brickHex],
  ["WHEAT", wheatHex],
  ["SHEEP", sheepHex],
  ["DESERT", desertHex]
]);

export const colorToSmallHouseImage = new Map<string, string>([
  ['RED', houseSmallRed],
  ['GREEN', houseSmallGreen],
  ['BLUE', houseSmallBlue],
  ['YELLOW', houseSmallYellow],
]);

export const colorToBigHouseImage = new Map<string, string>([
  ['RED', houseBigRed],
  ['GREEN', houseBigGreen],
  ['BLUE', houseBigBlue],
  ['YELLOW', houseBigYellow],
]);

export const colorToRoadImage = new Map<Color, string>([
  ['RED', roadRed],
  ['GREEN', roadGreen],
  ['BLUE', roadBlue],
  ['YELLOW', roadYellow],
]);

export const colorStringToColorHex = new Map<Color, string>([
  ['RED', '#fd6758'],
  ['GREEN', '#61b367'],
  ['BLUE', '#4b88bf'],
  ['YELLOW', '#febf32'],
]);

export const diceNumberToDotCount = new Map<number, number>([
  [2, 1],
  [3, 2],
  [4, 3],
  [5, 4],
  [6, 5],
  [8, 5],
  [9, 4],
  [10, 3],
  [11, 2],
  [12, 1]
]);

export const VERTEX_ROW_COUNTS = [3, 4, 4, 5, 5, 6, 6, 5, 5, 4, 4, 3];

export const PORT_CONFIGS: PortConfig[] = [
  { v1: [0,0], v2: [1,0], shipDx: -1.2, shipDy: -0.7, bridgeDx1: -0.5, bridgeDy1: 0.0, angle1: -60, bridgeDx2: -0.0, bridgeDy2: -0.45, angle2: 0 },
  { v1: [0,1], v2: [1,2], shipDx: 0.38, shipDy: -0.7, bridgeDx1: 0.40, bridgeDy1: -0.2, angle1: 60, bridgeDx2: -0.3, bridgeDy2: -0.45, angle2: -15 },
  { v1: [2,3], v2: [3,4], shipDx: 0.45, shipDy: -0.7, bridgeDx1: 0.40, bridgeDy1: -0.25, angle1: 60, bridgeDx2: -0.2, bridgeDy2: -0.45, angle2: 0 },
  { v1: [5,5], v2: [6,5], shipDx: 0.18, shipDy: -0.0, bridgeDx1: 0.35, bridgeDy1: 0.2, angle1: 120, bridgeDx2: 0.25, bridgeDy2: -0.45, angle2: 60 },
  { v1: [8,4], v2: [9,3], shipDx: -0.4, shipDy: 0.4, bridgeDx1: 0.0, bridgeDy1: 0.4, angle1: 180, bridgeDx2: 0.5, bridgeDy2: -0.1, angle2: 105 },
  { v1: [10,2], v2: [11,1], shipDx: -0.50, shipDy: 0.45, bridgeDx1: 0.0, bridgeDy1: 0.5, angle1: 180, bridgeDx2: 0.55, bridgeDy2: 0.0, angle2: 120 },
  { v1: [10,0], v2: [11,0], shipDx: -0.3, shipDy: 0.4, bridgeDx1: 0.25, bridgeDy1: 0.45, angle1: 180, bridgeDx2: -0.35, bridgeDy2: 0.3, angle2: 225 },
  { v1: [7,0], v2: [8,0], shipDx: -1.1, shipDy: 0.1, bridgeDx1: -0.3, bridgeDy1: 0.4, angle1: -120, bridgeDx2: -0.4, bridgeDy2: -0.25, angle2: -60 },
  { v1: [3,0], v2: [4,0], shipDx: -1.1, shipDy: 0.1, bridgeDx1: -0.25, bridgeDy1: 0.45, angle1: -120, bridgeDx2: -0.4, bridgeDy2: -0.25, angle2: -60 },
];


export const portTypeToPortImage = new Map<PortType, string>([
  ["WOOD", woodShip],
  ["STONE", stoneShip],
  ["BRICK", brickShip],
  ["WHEAT", wheatShip],
  ["SHEEP", sheepShip],
  ["THREE", threeShip]
]);

export const resourceToResourceCardImage = new Map<Resource, string>([
  ["WOOD", woodCard],
  ["STONE", stoneCard],
  ["BRICK", brickCard],
  ["WHEAT", wheatCard],
  ["SHEEP", sheepCard]
]);
