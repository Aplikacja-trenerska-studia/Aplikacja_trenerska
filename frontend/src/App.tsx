import { lazy } from 'react'
import { createBrowserRouter, createRoutesFromElements, Navigate, Route, RouterProvider } from 'react-router-dom'

import { AppLayout } from '@/components/layout/AppLayout'
import { ProtectedRoute } from '@/components/routing/ProtectedRoute'
import { GuestRoute } from '@/components/routing/GuestRoute'
import { HomePage } from '@/pages/HomePage'
const LoginPage = lazy(() => import('@/pages/LoginPage').then((module) => ({ default: module.LoginPage })))
const RegisterPage = lazy(() => import('@/pages/RegisterPage').then((module) => ({ default: module.RegisterPage })))
const ForgotPasswordPage = lazy(() => import('@/pages/ForgotPasswordPage').then((module) => ({ default: module.ForgotPasswordPage })))
const ResetPasswordPage = lazy(() => import('@/pages/ResetPasswordPage').then((module) => ({ default: module.ResetPasswordPage })))
const ConfirmationPage = lazy(() => import('@/pages/ConfirmationPage').then((module) => ({ default: module.ConfirmationPage })))
const ProfilePage = lazy(() => import('@/pages/ProfilePage').then((module) => ({ default: module.ProfilePage })))
const ExercisesPage = lazy(() => import('@/pages/ExercisesPage').then((module) => ({ default: module.ExercisesPage })))
const PlansPage = lazy(() => import('@/pages/PlansPage').then((module) => ({ default: module.PlansPage })))
const PlanDetailsPage = lazy(() => import('@/pages/PlanDetailsPage').then((module) => ({ default: module.PlanDetailsPage })))
const PlanCreatePage = lazy(() => import('@/pages/PlanCreatePage').then((module) => ({ default: module.PlanCreatePage })))
const PlanEditPage = lazy(() => import('@/pages/PlanEditPage').then((module) => ({ default: module.PlanEditPage })))
const WorkoutSessionPage = lazy(() => import('@/pages/WorkoutSessionPage').then((module) => ({ default: module.WorkoutSessionPage })))
const ProgressPage = lazy(() => import('@/pages/ProgressPage').then((module) => ({ default: module.ProgressPage })))
const CollaborationPage = lazy(() => import('@/pages/CollaborationPage').then((module) => ({ default: module.CollaborationPage })))
const TrainerPage = lazy(() => import('@/pages/TrainerPage').then((module) => ({ default: module.TrainerPage })))
import { TrainerRoute } from '@/components/routing/TrainerRoute'
import { AdminRoute } from '@/components/routing/AdminRoute'
const AdminPage = lazy(() => import('@/pages/AdminPage').then((module) => ({ default: module.AdminPage })))
const CalendarPage = lazy(() => import('@/pages/CalendarPage').then((module) => ({ default: module.CalendarPage })))
const StatsPage = lazy(() => import('@/pages/StatsPage').then((module) => ({ default: module.StatsPage })))
const CalculatorsPage = lazy(() => import('@/pages/CalculatorsPage').then((module) => ({ default: module.CalculatorsPage })))
const SharedPlanPage = lazy(() => import('@/pages/SharedPlanPage').then((module) => ({ default: module.SharedPlanPage })))
import { RouteError } from '@/components/routing/RouteError'
const ExerciseDetailsPage = lazy(() => import('@/pages/ExerciseDetailsPage').then((module) => ({ default: module.ExerciseDetailsPage })))
const PlanAssessmentPage = lazy(() => import('@/pages/PlanAssessmentPage').then((module) => ({ default: module.PlanAssessmentPage })))

const router = createBrowserRouter(createRoutesFromElements(
        <Route element={<AppLayout />} errorElement={<RouteError />}>
          <Route path="/" element={<HomePage />} />
          <Route element={<ProtectedRoute />}>
            <Route path="/profil" element={<ProfilePage />} />
            <Route path="/cwiczenia" element={<ExercisesPage />} />
            <Route path="/cwiczenia/:id" element={<ExerciseDetailsPage />} />
            <Route path="/plany" element={<PlansPage />} />
            <Route path="/plany/nowy" element={<PlanCreatePage />} />
            <Route path="/plany/:id/edytuj" element={<PlanEditPage />} />
            <Route path="/plany/:id/ocena" element={<PlanAssessmentPage />} />
            <Route path="/plany/:id" element={<PlanDetailsPage />} />
            <Route path="/trening" element={<WorkoutSessionPage />} />
            <Route path="/progres" element={<ProgressPage />} />
            <Route path="/kalendarz" element={<CalendarPage />} />
            <Route path="/statystyki" element={<StatsPage />} />
            <Route path="/kalkulatory" element={<CalculatorsPage />} />
            <Route path="/udostepnione/:token" element={<SharedPlanPage />} />
            <Route path="/wspolpraca" element={<CollaborationPage />} />
            <Route element={<TrainerRoute />}>
              <Route path="/trener" element={<TrainerPage />} />
            </Route>
            <Route element={<AdminRoute />}>
              <Route path="/admin" element={<AdminPage />} />
            </Route>
          </Route>
          <Route element={<GuestRoute />}>
            <Route path="/logowanie" element={<LoginPage />} />
            <Route path="/rejestracja" element={<RegisterPage />} />
          </Route>
          <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          <Route path="/reset-password" element={<ResetPasswordPage />} />
          <Route path="/confirm-email" element={<ConfirmationPage key="email" kind="email" />} />
          <Route path="/confirm-deletion" element={<ConfirmationPage key="deletion" kind="deletion" />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Route>
))

export default function App() {
  return <RouterProvider router={router} />
}
