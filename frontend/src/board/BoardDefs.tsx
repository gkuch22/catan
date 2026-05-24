
export default function BoardDefs({ R }: { R: number }) {
  return (
      <defs>
        <filter id="waves" x="-10%" y="-10%" width="120%" height="120%">
          <feTurbulence
              type="turbulence"
              baseFrequency="0.07"
              numOctaves="5"
              seed="7"
              result="noise"
          />
          <feDisplacementMap
              in="SourceGraphic"
              scale={R * 0.11}
              xChannelSelector="R"
              yChannelSelector="G"
          />
        </filter>
        <filter id="island" x="-5%" y="-5%" width="110%" height="110%">
          <feTurbulence
              type="turbulence"
              baseFrequency="0.09"
              numOctaves="5"
              seed="3"
              result="noise"
          />
          <feDisplacementMap
              in="SourceGraphic"
              in2="noise"
              scale={R * 0.08}
              xChannelSelector="R"
              yChannelSelector="G"
          />
        </filter>
      </defs>
  );
}