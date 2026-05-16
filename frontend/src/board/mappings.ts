import type {Resource} from "./types.ts";

import woodHex from "../assets/hexes/tree-hex.png";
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

