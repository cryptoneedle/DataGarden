import {createRouter, createWebHistory, type RouteRecordRaw} from 'vue-router'
import DefaultLayout from '@/layouts/DefaultLayout.vue'

const routes: RouteRecordRaw[] = [
    {
        path: '/',
        component: DefaultLayout,
        redirect: '/source',
        children: [
            {
                path: 'source',
                name: 'Source',
                component: () => import('@/views/source/index.vue'),
                meta: {title: '数据源管理'},
            },
            {
                path: 'source/catalog/create',
                name: 'SourceCatalogCreate',
                component: () => import('@/views/source/CatalogForm.vue'),
                meta: {title: '新增数据源'},
            },
            {
                path: 'source/catalog/:catalogName/edit',
                name: 'SourceCatalogEdit',
                component: () => import('@/views/source/CatalogForm.vue'),
                meta: {title: '编辑数据源'},
            },
            {
                path: 'doris',
                name: 'Doris',
                component: () => import('@/views/doris/index.vue'),
                meta: {title: 'Doris管理'},
            },
            {
                path: 'ods',
                name: 'Ods',
                component: () => import('@/views/ods/index.vue'),
                meta: {title: 'ODS管理'},
            },
        ],
    },
]

const router = createRouter({
    history: createWebHistory(),
    routes,
})

export default router