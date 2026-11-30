import { useState } from 'react';
import { NavLink, Outlet } from 'react-router';
import { createAdminService, adminDataSource } from '../api/admin-service.js';
import { SampleAdminContext } from '../features/admin/sample-admin-context.js';

export default function AdminLayout() {
  const [service] = useState(createAdminService);
  return (
    <SampleAdminContext.Provider value={service}>
      <section className="mb-7 rounded-card border border-primary bg-primary p-5 text-background sm:p-6">
        <p className="text-xs font-black tracking-[0.18em] text-accent">
          {adminDataSource === 'api'
            ? 'ADMIN PRODUCT MANAGEMENT · API'
            : 'ADMIN SANDBOX · MOCK'}
        </p>
        <p className="mt-3 max-w-3xl text-sm leading-relaxed text-white/80">
          {adminDataSource === 'api'
            ? '서버 관리자 상품과 옵션을 관리합니다. 등록·수정·판매 중지·논리 삭제 및 재고 변경은 실제 데이터에 반영됩니다.'
            : '관리자 UI 체험입니다. 사용자용 상품과 분리되어 있고 서버나 실제 재고를 변경하지 않습니다. 화면을 벗어나거나 새로고침·로그아웃하면 초기화됩니다.'}
        </p>
      </section>
      <nav
        aria-label="관리자 메뉴"
        className="mb-8 flex flex-wrap gap-2 border-b border-border pb-4 text-sm"
      >
        <NavLink
          to="/admin"
          end
          className="min-h-11 rounded-full px-4 py-3 font-bold hover:bg-surface"
        >
          상품 관리
        </NavLink>
        <NavLink
          to="/admin/products/new"
          className="min-h-11 rounded-full px-4 py-3 font-bold hover:bg-surface"
        >
          상품 등록
        </NavLink>
      </nav>
      <Outlet />
    </SampleAdminContext.Provider>
  );
}
