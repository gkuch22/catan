declare module 'react-map-interaction' {
  import type { ComponentType, ReactNode } from 'react';

  export type MapInteractionValue = {
    scale: number;
    translation: {
      x: number;
      y: number;
    };
  };

  export type MapInteractionProps = {
    children?: ReactNode;
    value?: MapInteractionValue;
    defaultValue?: MapInteractionValue;
    onChange?: (value: MapInteractionValue) => void;
    disableZoom?: boolean;
    disablePan?: boolean;
    translationBounds?: {
      xMin?: number;
      xMax?: number;
      yMin?: number;
      yMax?: number;
    };
    minScale?: number;
    maxScale?: number;
    showControls?: boolean;
    plusBtnContents?: ReactNode;
    minusBtnContents?: ReactNode;
    controlsClass?: string;
    btnClass?: string;
    plusBtnClass?: string;
    minusBtnClass?: string;
  };

  export const MapInteractionCSS: ComponentType<MapInteractionProps>;
  export const MapInteraction: ComponentType<MapInteractionProps>;
}
