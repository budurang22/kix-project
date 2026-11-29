import { Link } from 'react-router';
import { useSampleCommerce } from '../../hooks/use-sample-commerce.js';
import { isProductAvailable } from '../../utils/product-selection.js';
import LikeButton from '../engagement/LikeButton.jsx';
import ProductImage from './ProductImage.jsx';

export default function ProductCard({ product: source }) {
  const { applyInventory } = useSampleCommerce();
  const product = applyInventory(source);
  const isAvailable = isProductAvailable(product);
  const statusLabel =
    product.status === 'STOPPED' ? '판매 중지' : isAvailable ? '' : '품절';

  return (
    <article className="group min-w-0">
      <Link
        to={'/products/' + product.id}
        className="block rounded-card focus-visible:outline-offset-4"
      >
        <div className="relative">
          <ProductImage name={product.name} imageUrl={product.imageUrl} />
          {statusLabel && (
            <span className="absolute bottom-3 left-3 rounded-button bg-primary px-3 py-2 text-xs font-bold text-background">
              {statusLabel}
            </span>
          )}
        </div>
        <p className="mt-4 text-xs font-bold tracking-wide text-secondary">
          {product.brand}
        </p>
        <h2 className="mt-1 line-clamp-2 min-h-10 text-sm font-bold group-hover:underline sm:text-base">
          {product.name}
        </h2>
        <p className="mt-2 font-black">
          {product.price.toLocaleString('ko-KR')}원
        </p>
      </Link>
      {product.source !== 'api' && <LikeButton product={product} />}
    </article>
  );
}
