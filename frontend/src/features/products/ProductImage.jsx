import { useState } from 'react';
import { getProductImageSource } from '../../utils/product-image-source.js';

export default function ProductImage({
  name,
  imageUrl,
  className = '',
  priority = false,
}) {
  const source = getProductImageSource(imageUrl);
  return (
    <div
      className={
        'flex aspect-square items-center justify-center overflow-hidden rounded-card bg-surface ' +
        className
      }
    >
      <ImageContent
        key={source}
        source={source}
        name={name}
        priority={priority}
      />
    </div>
  );
}

function ImageContent({ source, name, priority }) {
  const [hasFailed, setHasFailed] = useState(false);
  if (source && !hasFailed) {
    return (
      <img
        src={source}
        alt={name}
        loading={priority ? 'eager' : 'lazy'}
        fetchPriority={priority ? 'high' : 'auto'}
        decoding="async"
        referrerPolicy="no-referrer"
        className="h-full w-full object-contain"
        onError={() => setHasFailed(true)}
      />
    );
  }
  return (
    <div
      role="img"
      aria-label={name + ' 이미지 준비 중'}
      className="px-3 text-center text-secondary"
    >
      <span
        aria-hidden="true"
        className="block text-4xl font-black italic tracking-tighter opacity-35"
      >
        KIX.
      </span>
      <span className="mt-3 block text-[10px] font-bold tracking-[0.15em]">
        IMAGE COMING SOON
      </span>
    </div>
  );
}
